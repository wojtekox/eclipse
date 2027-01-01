$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
$type = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$task = $asTask.MakeGenericMethod($type).Invoke($null, @($type::RequestAsync()))
$task.Wait()
$manager = $task.Result
while (Get-Process -Id __PID__ -ErrorAction SilentlyContinue) {
  $line = 'none'
  try {
    $session = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
    if ($session) {
      $time = $session.GetTimelineProperties()
      $status = $session.GetPlaybackInfo().PlaybackStatus
      $age = ([DateTimeOffset]::Now - $time.LastUpdatedTime).TotalMilliseconds
      $line = '{0};{1};{2};{3}' -f [long]$time.Position.TotalMilliseconds, [long]$time.EndTime.TotalMilliseconds, $status, [long]$age
    }
  } catch { }
  [Console]::Out.WriteLine($line)
  [Console]::Out.Flush()
  Start-Sleep -Milliseconds 1000
}
