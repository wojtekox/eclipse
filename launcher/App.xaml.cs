using System;
using System.IO;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;

namespace EclipseLauncher
{
    public partial class App : Application
    {
        protected override async void OnStartup(StartupEventArgs e)
        {
            base.OnStartup(e);
            // Used by the build server: install into an empty folder and report the result.
            if (e.Args.Length == 2 && e.Args[0] == "--selftest")
            {
                Shutdown(await SelfTest(e.Args[1]));
                return;
            }
            var window = new MainWindow();
            window.Show();
            if (e.Args.Length == 2 && e.Args[0] == "--screenshot")
            {
                await Task.Delay(6000);
                window.Screenshot(e.Args[1]);
                Shutdown(0);
            }
        }

        private static async Task<int> SelfTest(string folder)
        {
            var log = Path.Combine(folder, "selftest.log");
            try
            {
                Core.Root = folder;
                Directory.CreateDirectory(folder);
                File.WriteAllText(Path.Combine(folder, "launcher_profiles.json"), "{\"profiles\":{},\"version\":3}");
                var builds = await Core.Builds();
                File.AppendAllText(log, "builds: " + builds.Count + "\n");
                await Core.Install(builds.First(), 3, new Progress<Tuple<int, string>>(_ => { }));
                var game = builds.First().Game;
                var found = await Core.Search("sodium", game);
                File.AppendAllText(log, "search: " + found.Count + "\n");
                await Core.InstallMod(found.First().Id, game);
                foreach (var mod in Core.InstalledMods(game)) File.AppendAllText(log, "mod: " + Path.GetFileName(mod) + "\n");
                File.AppendAllText(log, File.ReadAllText(Path.Combine(folder, "launcher_profiles.json")) + "\nOK\n");
                return 0;
            }
            catch (Exception error)
            {
                File.AppendAllText(log, error + "\n");
                return 1;
            }
        }
    }
}
