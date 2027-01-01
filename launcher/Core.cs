using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Net.Http;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using System.Web.Script.Serialization;

namespace EclipseLauncher
{
    /// <summary>One published Eclipse build for one Minecraft version.</summary>
    public class Build
    {
        public string Name, Game, Url, Notes, Date;
        public override string ToString() => Name + "  ·  Minecraft " + Game;
    }

    public class Project
    {
        public string Id, Title, Author, Description, Icon;
        public long Downloads;
    }

    public class Settings
    {
        public int Ram = 4;
        public string Selected = "";
        public bool CloseAfterPlay = false;
    }

    /// <summary>All the work of the launcher, without any UI.</summary>
    public static class Core
    {
        public const string Repo = "wojtekox/eclipse";
        public static string Root = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".minecraft");
        private static readonly HttpClient Http = CreateClient();
        private static readonly JavaScriptSerializer Json = new JavaScriptSerializer { MaxJsonLength = int.MaxValue };

        private static HttpClient CreateClient()
        {
            var client = new HttpClient { Timeout = TimeSpan.FromMinutes(3) };
            client.DefaultRequestHeaders.UserAgent.ParseAdd("wojtekox-eclipse-launcher/1.0");
            return client;
        }

        public static string Home => Path.Combine(Root, "eclipse");
        public static string GameDir(string game) => Path.Combine(Home, game);
        public static string ModsDir(string game) => Path.Combine(GameDir(game), "mods");

        // ---- small helpers

        private static async Task<object> Get(string url) => Json.DeserializeObject(await Http.GetStringAsync(url));
        private static Dictionary<string, object> Obj(object o) => (Dictionary<string, object>)o;
        private static object[] Arr(object o) => (object[])o;
        private static string Str(object o, string key) =>
            Obj(o).TryGetValue(key, out var v) && v != null ? v.ToString() : null;

        private static async Task Download(string url, string target, string sha512 = null)
        {
            var host = new Uri(url);
            if (host.Scheme != "https" || (host.Host != "github.com" && host.Host != "cdn.modrinth.com"))
                throw new InvalidOperationException("Odrzucono podejrzany adres: " + url);
            var data = await Http.GetByteArrayAsync(url);
            if (sha512 != null)
            {
                using (var sha = SHA512.Create())
                {
                    var hash = BitConverter.ToString(sha.ComputeHash(data)).Replace("-", "").ToLowerInvariant();
                    if (hash != sha512) throw new InvalidOperationException("Plik uszkodzony, spróbuj ponownie");
                }
            }
            Directory.CreateDirectory(Path.GetDirectoryName(target));
            var temp = target + ".part";
            File.WriteAllBytes(temp, data);
            if (File.Exists(target)) File.Delete(target);
            File.Move(temp, target);
        }

        // ---- settings

        private static string SettingsFile => Path.Combine(Home, "launcher.json");

        public static Settings LoadSettings()
        {
            try { if (File.Exists(SettingsFile)) return Json.Deserialize<Settings>(File.ReadAllText(SettingsFile)); }
            catch (Exception) { /* damaged file: use defaults */ }
            return new Settings();
        }

        public static void SaveSettings(Settings settings)
        {
            Directory.CreateDirectory(Home);
            File.WriteAllText(SettingsFile, Json.Serialize(settings));
        }

        // ---- Eclipse releases

        public static async Task<List<Build>> Builds()
        {
            var cache = Path.Combine(Home, "releases.json");
            string text;
            try
            {
                text = await Http.GetStringAsync("https://api.github.com/repos/" + Repo + "/releases?per_page=40");
                Directory.CreateDirectory(Home);
                File.WriteAllText(cache, text);
            }
            catch (Exception) when (File.Exists(cache)) { text = File.ReadAllText(cache); }

            var builds = new List<Build>();
            foreach (var release in Arr(Json.DeserializeObject(text)))
            {
                foreach (var asset in Arr(Obj(release)["assets"]))
                {
                    var match = Regex.Match(Str(asset, "name"), @"^eclipse-mc([0-9.]+)\.jar$");
                    if (!match.Success) continue;
                    builds.Add(new Build
                    {
                        Name = Str(release, "name"),
                        Game = match.Groups[1].Value,
                        Url = Str(asset, "browser_download_url"),
                        Notes = Str(release, "body") ?? "",
                        Date = (Str(release, "published_at") ?? "").Split('T')[0]
                    });
                }
            }
            return builds;
        }

        // ---- installing and starting

        private static async Task<Dictionary<string, object>> ModVersion(string project, string game, bool fabric)
        {
            var url = "https://api.modrinth.com/v2/project/" + Uri.EscapeDataString(project) + "/version?game_versions="
                      + Uri.EscapeDataString("[\"" + game + "\"]") + (fabric ? "&loaders=" + Uri.EscapeDataString("[\"fabric\"]") : "");
            var versions = Arr(await Get(url));
            var best = versions.FirstOrDefault(v => Str(v, "version_type") == "release") ?? versions.FirstOrDefault();
            return best == null ? null : Obj(best);
        }

        private static Dictionary<string, object> PrimaryFile(Dictionary<string, object> version)
        {
            var files = Arr(version["files"]);
            return Obj(files.FirstOrDefault(f => (bool)Obj(f)["primary"]) ?? files[0]);
        }

        private static string SafeName(string name)
        {
            if (name != Path.GetFileName(name) || !name.EndsWith(".jar"))
                throw new InvalidOperationException("Odrzucono podejrzany plik: " + name);
            return name;
        }

        /// <summary>Puts Fabric, Fabric API and Eclipse in place and creates the profile.</summary>
        public static async Task Install(Build build, int ram, IProgress<Tuple<int, string>> progress)
        {
            var profiles = new[] { "launcher_profiles.json", "launcher_profiles_microsoft_store.json" }
                .Select(n => Path.Combine(Root, n)).Where(File.Exists).ToList();
            if (profiles.Count == 0)
                throw new InvalidOperationException("Najpierw uruchom raz oficjalny Minecraft Launcher, potem wróć tutaj.");

            progress.Report(Tuple.Create(10, "Sprawdzam Fabric…"));
            var loaders = Arr(await Get("https://meta.fabricmc.net/v2/versions/loader/" + build.Game));
            if (loaders.Length == 0) throw new InvalidOperationException("Fabric nie obsługuje " + build.Game);
            var stable = loaders.FirstOrDefault(l => (bool)Obj(Obj(l)["loader"])["stable"]) ?? loaders[0];
            var loader = Str(Obj(stable)["loader"], "version");
            var profileText = await Http.GetStringAsync(
                "https://meta.fabricmc.net/v2/versions/loader/" + build.Game + "/" + loader + "/profile/json");
            var id = Str(Json.DeserializeObject(profileText), "id");
            if (id == null || id != Path.GetFileName(id)) throw new InvalidOperationException("Zła odpowiedź Fabric");
            Directory.CreateDirectory(Path.Combine(Root, "versions", id));
            File.WriteAllText(Path.Combine(Root, "versions", id, id + ".json"), profileText);

            var mods = ModsDir(build.Game);
            Directory.CreateDirectory(mods);
            var options = Path.Combine(Root, "options.txt");
            if (File.Exists(options) && !File.Exists(Path.Combine(GameDir(build.Game), "options.txt")))
                File.Copy(options, Path.Combine(GameDir(build.Game), "options.txt"));

            progress.Report(Tuple.Create(35, "Pobieram " + build.Name + "…"));
            var incoming = Path.Combine(mods, "eclipse.download");
            await Download(build.Url, incoming);
            foreach (var old in Directory.GetFiles(mods, "eclipse-*.jar*")) File.Delete(old);
            var version = Regex.Replace(build.Name, "[^0-9.]", "");
            File.Move(incoming, Path.Combine(mods, "eclipse-" + version + ".jar"));

            progress.Report(Tuple.Create(65, "Pobieram Fabric API…"));
            var api = await ModVersion("fabric-api", build.Game, true);
            if (api == null) throw new InvalidOperationException("Brak Fabric API dla " + build.Game);
            var file = PrimaryFile(api);
            var name = SafeName((string)file["filename"]);
            if (!File.Exists(Path.Combine(mods, name)))
            {
                foreach (var old in Directory.GetFiles(mods, "fabric-api*.jar")) File.Delete(old);
                await Download((string)file["url"], Path.Combine(mods, name), Str(file["hashes"], "sha512"));
            }

            progress.Report(Tuple.Create(90, "Tworzę profil…"));
            foreach (var path in profiles) WriteProfile(path, id, GameDir(build.Game), ram);
            progress.Report(Tuple.Create(100, "Gotowe"));
        }

        private static void WriteProfile(string path, string versionId, string gameDir, int ram)
        {
            var text = File.ReadAllText(path);
            var root = Obj(Json.DeserializeObject(text));
            File.WriteAllText(path + ".eclipse-backup", text);
            if (!root.TryGetValue("profiles", out var list) || list == null) root["profiles"] = list = new Dictionary<string, object>();
            var now = DateTime.UtcNow.ToString("yyyy-MM-ddTHH:mm:ss.fffZ");
            Obj(list)["eclipse"] = new Dictionary<string, object>
            {
                { "name", "Eclipse" }, { "type", "custom" }, { "created", now }, { "lastUsed", now },
                { "icon", "Furnace" }, { "lastVersionId", versionId }, { "gameDir", gameDir },
                { "javaArgs", "-Xmx" + ram + "G -XX:+UnlockExperimentalVMOptions -XX:+UseG1GC" }
            };
            File.WriteAllText(path, Json.Serialize(root), new UTF8Encoding(false));
        }

        /// <summary>The official launcher overwrites profiles on exit, so it must be closed.</summary>
        public static bool OfficialRunning() =>
            Process.GetProcessesByName("MinecraftLauncher").Length + Process.GetProcessesByName("Minecraft").Length > 0;

        public static bool OpenOfficial()
        {
            var local = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
            if (Directory.Exists(Path.Combine(local, "Packages", "Microsoft.4297127D64EC6_8wekyb3d8bbwe")))
            {
                Process.Start("explorer.exe", @"shell:AppsFolder\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft");
                return true;
            }
            foreach (var folder in new[] { Environment.SpecialFolder.ProgramFilesX86, Environment.SpecialFolder.ProgramFiles })
            {
                var exe = Path.Combine(Environment.GetFolderPath(folder), "Minecraft Launcher", "MinecraftLauncher.exe");
                if (!File.Exists(exe)) continue;
                Process.Start(exe);
                return true;
            }
            return false;
        }

        // ---- mods

        public static async Task<List<Project>> Search(string query, string game)
        {
            var facets = "[[\"project_type:mod\"],[\"versions:" + game + "\"],[\"categories:fabric\"]]";
            var result = await Get("https://api.modrinth.com/v2/search?limit=30&index=" + (query == "" ? "downloads" : "relevance")
                                   + "&query=" + Uri.EscapeDataString(query) + "&facets=" + Uri.EscapeDataString(facets));
            return Arr(Obj(result)["hits"]).Select(h => new Project
            {
                Id = Str(h, "project_id"), Title = Str(h, "title"), Author = Str(h, "author"),
                Description = Str(h, "description"), Icon = Str(h, "icon_url"),
                Downloads = Convert.ToInt64(Obj(h)["downloads"])
            }).ToList();
        }

        /// <summary>Downloads a mod with everything it requires; returns the number of new files.</summary>
        public static async Task<int> InstallMod(string project, string game, HashSet<string> seen = null)
        {
            seen = seen ?? new HashSet<string>();
            if (!seen.Add(project)) return 0;
            var version = await ModVersion(project, game, true);
            if (version == null) throw new InvalidOperationException("Brak wersji dla " + game);
            var count = 0;
            foreach (var dependency in Arr(version["dependencies"]))
            {
                var id = Str(dependency, "project_id");
                // P7dR8mSH is Fabric API, which Install() already takes care of.
                if (Str(dependency, "dependency_type") == "required" && id != null && id != "P7dR8mSH")
                    count += await InstallMod(id, game, seen);
            }
            var file = PrimaryFile(version);
            var target = Path.Combine(ModsDir(game), SafeName((string)file["filename"]));
            if (File.Exists(target) || File.Exists(target + ".disabled")) return count;
            await Download((string)file["url"], target, Str(file["hashes"], "sha512"));
            return count + 1;
        }

        public static List<string> InstalledMods(string game) =>
            !Directory.Exists(ModsDir(game)) ? new List<string>()
                : Directory.GetFiles(ModsDir(game)).Where(f => f.EndsWith(".jar") || f.EndsWith(".jar.disabled"))
                    .OrderBy(Path.GetFileName).ToList();

        public static bool Required(string file)
        {
            var name = Path.GetFileName(file).ToLowerInvariant();
            return name.StartsWith("eclipse-") || name.StartsWith("fabric-api");
        }

        public static void Toggle(string file) =>
            File.Move(file, file.EndsWith(".disabled") ? file.Substring(0, file.Length - ".disabled".Length) : file + ".disabled");
    }
}
