using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Media.Imaging;
using System.Windows.Shapes;

namespace EclipseLauncher
{
    public partial class MainWindow : Window
    {
        private readonly Settings settings = Core.LoadSettings();
        private List<Build> builds = new List<Build>();
        private bool busy;

        public MainWindow()
        {
            InitializeComponent();
            VersionLabel.Text = "Launcher " + GetType().Assembly.GetName().Version.ToString(3);
            Ram.Value = settings.Ram;
            CloseAfter.IsChecked = settings.CloseAfterPlay;
            RamLabel.Text = "Pamięć dla gry: " + settings.Ram + " GB";
            Highlight("Home");
            Loaded += async (s, e) =>
            {
                Animate();
                await LoadBuilds();
            };
        }

        private Build Selected => Versions.SelectedItem as Build;
        private string Game => Selected?.Game ?? "1.21.11";

        private async Task LoadBuilds()
        {
            try
            {
                builds = await Core.Builds();
                Versions.ItemsSource = builds;
                // Keep a deliberately chosen older build, otherwise follow the newest one.
                Versions.SelectedItem = builds.FirstOrDefault(b => b.ToString() == settings.Selected) ?? builds.FirstOrDefault();
                PlayButton.IsEnabled = builds.Count > 0;
                Subtitle.Text = builds.Count > 0 ? "Najnowsza wersja: " + builds[0].Name : "Nie ma jeszcze żadnej wersji";
                Releases.Children.Clear();
                foreach (var b in builds) Releases.Children.Add(Card(b.Name + "   " + b.Date, b.Notes.Trim(), null));
            }
            catch (Exception error)
            {
                Subtitle.Text = "Brak połączenia z GitHubem";
                Status.Text = error.Message;
            }
        }

        // ---- looks

        private void Animate()
        {
            var random = new Random(4);
            for (var i = 0; i < 90; i++)
            {
                var size = 1 + random.NextDouble() * 2;
                var star = new Ellipse { Width = size, Height = size, Fill = Brushes.White };
                var x = random.NextDouble() * 1040;
                Canvas.SetLeft(star, x);
                Canvas.SetTop(star, random.NextDouble() * 660);
                Stars.Children.Add(star);
                star.BeginAnimation(OpacityProperty, new DoubleAnimation(0.08, 0.8, TimeSpan.FromSeconds(1 + random.NextDouble() * 3))
                    { AutoReverse = true, RepeatBehavior = RepeatBehavior.Forever });
                star.BeginAnimation(Canvas.LeftProperty, new DoubleAnimation(x, x + 40, TimeSpan.FromSeconds(12 + random.NextDouble() * 20))
                    { AutoReverse = true, RepeatBehavior = RepeatBehavior.Forever });
            }
            var pulse = new DoubleAnimation(0.92, 1.12, TimeSpan.FromSeconds(2.4))
                { AutoReverse = true, RepeatBehavior = RepeatBehavior.Forever, EasingFunction = new SineEase() };
            Glow.RenderTransform.BeginAnimation(ScaleTransform.ScaleXProperty, pulse);
            Glow.RenderTransform.BeginAnimation(ScaleTransform.ScaleYProperty, pulse);
            Shell.BeginAnimation(OpacityProperty, new DoubleAnimation(0, 1, TimeSpan.FromSeconds(0.4)));
        }

        private static void Appear(FrameworkElement element, double delay = 0)
        {
            var move = new TranslateTransform(0, 18);
            element.RenderTransform = move;
            element.Opacity = 0;
            var begin = TimeSpan.FromSeconds(delay);
            element.BeginAnimation(OpacityProperty, new DoubleAnimation(1, TimeSpan.FromSeconds(0.25)) { BeginTime = begin });
            move.BeginAnimation(TranslateTransform.YProperty, new DoubleAnimation(0, TimeSpan.FromSeconds(0.3))
                { BeginTime = begin, EasingFunction = new CubicEase() });
        }

        private Border Card(string title, string detail, Button action, string icon = null)
        {
            var text = new StackPanel { VerticalAlignment = VerticalAlignment.Center };
            text.Children.Add(new TextBlock { Text = title, FontSize = 14, FontWeight = FontWeights.SemiBold, TextTrimming = TextTrimming.CharacterEllipsis });
            text.Children.Add(new TextBlock { Text = detail, FontSize = 12, Foreground = (Brush)FindResource("Muted"), TextWrapping = TextWrapping.Wrap, MaxHeight = 52 });
            var row = new DockPanel();
            if (action != null)
            {
                DockPanel.SetDock(action, Dock.Right);
                action.Margin = new Thickness(12, 0, 0, 0);
                action.VerticalAlignment = VerticalAlignment.Center;
                row.Children.Add(action);
            }
            if (icon != null && icon.StartsWith("https://cdn.modrinth.com/"))
            {
                try
                {
                    // WebP icons only show if Windows has a codec for them.
                    var image = new Image { Width = 40, Height = 40, Margin = new Thickness(0, 0, 12, 0), Source = new BitmapImage(new Uri(icon)) };
                    DockPanel.SetDock(image, Dock.Left);
                    row.Children.Add(image);
                }
                catch (Exception) { /* no icon */ }
            }
            row.Children.Add(text);
            return new Border { Child = row, Background = (Brush)FindResource("Card"), CornerRadius = new CornerRadius(12), Padding = new Thickness(14, 10, 14, 10), Margin = new Thickness(0, 0, 8, 8) };
        }

        // ---- navigation

        private void Highlight(string page)
        {
            foreach (var button in Navigation.Children.OfType<Button>())
                button.Background = (string)button.Tag == page ? (Brush)FindResource("Accent") : Brushes.Transparent;
        }

        private async void Navigate(object sender, RoutedEventArgs e)
        {
            var page = (string)((Button)sender).Tag;
            Highlight(page);
            foreach (var view in new FrameworkElement[] { Home, Mods, Installed, News, Options })
                view.Visibility = view.Name == page ? Visibility.Visible : Visibility.Collapsed;
            Appear((FrameworkElement)FindName(page));
            if (page == "Installed") ShowInstalled();
            if (page == "Mods" && Results.Children.Count == 0) await SearchMods();
        }

        private void Drag(object sender, MouseButtonEventArgs e)
        {
            if (e.ButtonState == MouseButtonState.Pressed) DragMove();
        }

        private void Minimize(object sender, RoutedEventArgs e) => WindowState = WindowState.Minimized;
        private void CloseWindow(object sender, RoutedEventArgs e) => Close();

        // ---- playing

        private void VersionChanged(object sender, SelectionChangedEventArgs e)
        {
            if (Selected == null) return;
            // An empty value means "always the newest".
            settings.Selected = Selected == builds.FirstOrDefault() ? "" : Selected.ToString();
            Core.SaveSettings(settings);
            Results.Children.Clear();
        }

        private async void Play(object sender, RoutedEventArgs e)
        {
            if (busy || Selected == null) return;
            if (Core.OfficialRunning())
            {
                Status.Text = "Zamknij oficjalny Minecraft Launcher i kliknij Graj jeszcze raz.";
                return;
            }
            busy = true;
            PlayButton.IsEnabled = false;
            try
            {
                var progress = new Progress<Tuple<int, string>>(p =>
                {
                    Progress.BeginAnimation(ProgressBar.ValueProperty, new DoubleAnimation(p.Item1, TimeSpan.FromSeconds(0.3)));
                    Status.Text = p.Item2;
                });
                await Core.Install(Selected, settings.Ram, progress);
                await Task.Delay(300);
                Status.Text = Core.OpenOfficial()
                    ? "Gotowe. W oficjalnym launcherze wybierz profil Eclipse i kliknij Graj."
                    : "Gotowe. Otwórz Minecraft Launcher i wybierz profil Eclipse.";
                if (settings.CloseAfterPlay) Close();
            }
            catch (Exception error)
            {
                Status.Text = "Nie udało się: " + error.Message;
            }
            busy = false;
            PlayButton.IsEnabled = true;
        }

        // ---- mods

        private async void SearchClick(object sender, RoutedEventArgs e) => await SearchMods();

        private async void QueryKey(object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Enter) await SearchMods();
        }

        private async Task SearchMods()
        {
            ModStatus.Text = "Szukam…";
            try
            {
                var game = Game;
                var found = await Core.Search(Query.Text.Trim(), game);
                Results.Children.Clear();
                var index = 0;
                foreach (var project in found)
                {
                    var button = new Button { Content = "Pobierz", Background = (Brush)FindResource("Accent") };
                    button.Click += async (s, e) =>
                    {
                        button.IsEnabled = false;
                        ModStatus.Text = "Pobieram " + project.Title + "…";
                        try
                        {
                            var count = await Core.InstallMod(project.Id, game);
                            button.Content = "Pobrano";
                            ModStatus.Text = count == 0 ? "To już jest zainstalowane" : "Pobrane pliki: " + count;
                        }
                        catch (Exception error)
                        {
                            button.IsEnabled = true;
                            ModStatus.Text = "Nie udało się: " + error.Message;
                        }
                    };
                    var card = Card(project.Title + "  ·  " + project.Author, project.Description, button, project.Icon);
                    Results.Children.Add(card);
                    Appear(card, Math.Min(index++, 8) * 0.04);
                }
                ModStatus.Text = "Mody dla Minecraft " + game + ": " + found.Count;
            }
            catch (Exception error)
            {
                ModStatus.Text = "Brak połączenia z Modrinth: " + error.Message;
            }
        }

        private void ShowInstalled()
        {
            Files.Children.Clear();
            var game = Game;
            foreach (var file in Core.InstalledMods(game))
            {
                var off = file.EndsWith(".disabled");
                var buttons = new StackPanel { Orientation = Orientation.Horizontal };
                if (!Core.Required(file))
                {
                    var toggle = new Button { Content = off ? "Włącz" : "Wyłącz" };
                    toggle.Click += (s, e) => Change(() => Core.Toggle(file));
                    var delete = new Button { Content = "Usuń", Margin = new Thickness(8, 0, 0, 0) };
                    delete.Click += (s, e) => Change(() => File.Delete(file));
                    buttons.Children.Add(toggle);
                    buttons.Children.Add(delete);
                }
                var state = Core.Required(file) ? "wymagany" : off ? "wyłączony" : "włączony";
                var wrapper = new Button { Content = buttons, Background = Brushes.Transparent, Padding = new Thickness(0), Cursor = Cursors.Arrow };
                Files.Children.Add(Card(System.IO.Path.GetFileName(file).Replace(".disabled", ""), state, wrapper));
            }
            if (Files.Children.Count == 0) Files.Children.Add(Card("Nic tu jeszcze nie ma", "Kliknij Graj, żeby zainstalować Eclipse " + game, null));
        }

        private void Change(Action action)
        {
            try { action(); }
            catch (Exception error) { MessageBox.Show("Zamknij najpierw grę.\n\n" + error.Message, "Eclipse"); }
            ShowInstalled();
        }

        // ---- settings

        private void RamChanged(object sender, RoutedPropertyChangedEventArgs<double> e)
        {
            if (!IsInitialized || RamLabel == null) return;
            settings.Ram = (int)e.NewValue;
            RamLabel.Text = "Pamięć dla gry: " + settings.Ram + " GB";
            if (IsLoaded) Core.SaveSettings(settings);
        }

        private void OptionChanged(object sender, RoutedEventArgs e)
        {
            settings.CloseAfterPlay = CloseAfter.IsChecked == true;
            Core.SaveSettings(settings);
        }

        private static void Open(string folder)
        {
            Directory.CreateDirectory(folder);
            Process.Start("explorer.exe", "\"" + folder + "\"");
        }

        private void OpenMods(object sender, RoutedEventArgs e) => Open(Core.ModsDir(Game));
        private void OpenGame(object sender, RoutedEventArgs e) => Open(Core.GameDir(Game));

        /// <summary>Saves a picture of the window, used to check the design on the build server.</summary>
        public void Screenshot(string file)
        {
            var bitmap = new RenderTargetBitmap((int)ActualWidth, (int)ActualHeight, 96, 96, PixelFormats.Pbgra32);
            bitmap.Render(Shell);
            var encoder = new JpegBitmapEncoder { QualityLevel = 70 };
            encoder.Frames.Add(BitmapFrame.Create(bitmap));
            using (var stream = File.Create(file)) encoder.Save(stream);
        }
    }
}
