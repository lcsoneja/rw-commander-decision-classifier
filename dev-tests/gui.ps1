param(
  [Parameter(Mandatory=$true)][string]$Action,
  [string]$Arg1 = "",
  [string]$Arg2 = "",
  [string]$Arg3 = ""
)
Add-Type -TypeDefinition @"
using System;
using System.Runtime.InteropServices;
public class GuiNative {
  [DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
  [DllImport("user32.dll")] public static extern bool SetCursorPos(int X, int Y);
  [DllImport("user32.dll")] public static extern void mouse_event(uint dwFlags, uint dx, uint dy, uint dwData, UIntPtr dwExtraInfo);
  [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr hWnd, out RECT lpRect);
  [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);
  [DllImport("user32.dll")] public static extern void SwitchToThisWindow(IntPtr hWnd, bool fUnknown);
  [DllImport("user32.dll")] public static extern bool BringWindowToTop(IntPtr hWnd);
  [DllImport("user32.dll")] public static extern bool SetWindowPos(IntPtr hWnd, IntPtr hWndInsertAfter, int X, int Y, int cx, int cy, uint uFlags);
  [DllImport("user32.dll")] public static extern bool SystemParametersInfo(uint uiAction, uint uiParam, IntPtr pvParam, uint fWinIni);
  [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr hWnd, out uint lpdwProcessId);
  [DllImport("kernel32.dll")] public static extern uint GetCurrentThreadId();
  [DllImport("user32.dll")] public static extern bool AttachThreadInput(uint idAttach, uint idAttachTo, bool fAttach);
  [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);
  [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
  [DllImport("user32.dll")] public static extern bool GetCursorPos(out POINT p);
  [DllImport("user32.dll")] public static extern uint MapVirtualKey(uint uCode, uint uMapType);
  [DllImport("user32.dll")] public static extern void keybd_event(byte bVk, byte bScan, uint dwFlags, UIntPtr dwExtraInfo);
  public struct RECT { public int Left, Top, Right, Bottom; }
  public struct POINT { public int X, Y; }
}
"@
[GuiNative]::SetProcessDPIAware() | Out-Null
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing

function Ensure-GameForeground(){
  $p=Get-Process | Where-Object { $_.MainWindowTitle -like "*Rusted Warfare*" } | Select-Object -First 1
  if($null -eq $p){ throw "Rusted Warfare window not found" }
  $hwnd=$p.MainWindowHandle
  $fg=[GuiNative]::GetForegroundWindow()
  if($fg -ne $hwnd){
    # Permit foreground activation, then attach to the current foreground thread.
    [GuiNative]::SystemParametersInfo(0x2001,[uint32]0,[IntPtr]::Zero,0) | Out-Null
    $fgTid=[GuiNative]::GetWindowThreadProcessId($fg,[ref]0)
    $curTid=[GuiNative]::GetCurrentThreadId()
    [GuiNative]::AttachThreadInput($curTid,$fgTid,$true) | Out-Null
    [GuiNative]::ShowWindow($hwnd,9) | Out-Null
    [GuiNative]::BringWindowToTop($hwnd) | Out-Null
    [GuiNative]::SetForegroundWindow($hwnd) | Out-Null
    [GuiNative]::SetWindowPos($hwnd,[IntPtr](-1),0,0,0,0,0x0043) | Out-Null
    [GuiNative]::AttachThreadInput($curTid,$fgTid,$false) | Out-Null
    Start-Sleep -Milliseconds 350
    $fg=[GuiNative]::GetForegroundWindow()
    if($fg -ne $hwnd){
      # As a last resort, minimize the foreground window if it is the harness terminal.
      $fgProc=Get-Process | Where-Object { $_.MainWindowHandle -eq $fg } | Select-Object -First 1
      if($null -ne $fgProc -and ($fgProc.ProcessName -eq 'WindowsTerminal' -or $fgProc.ProcessName -eq 'powershell' -or $fgProc.ProcessName -eq 'cmd')){
        [GuiNative]::ShowWindow($fg,6) | Out-Null
        Start-Sleep -Milliseconds 300
        [GuiNative]::SetForegroundWindow($hwnd) | Out-Null
        Start-Sleep -Milliseconds 300
        $fg=[GuiNative]::GetForegroundWindow()
      }
    }
    if($fg -ne $hwnd){ throw ("Rusted Warfare is not foreground (fg=" + $fg + ", hwnd=" + $hwnd + ")") }
  }
}
function Move-To([int]$x,[int]$y){ Ensure-GameForeground; [GuiNative]::SetCursorPos($x,$y) | Out-Null; Start-Sleep -Milliseconds 60 }
function Click-At([int]$x,[int]$y,[string]$button="left",[int]$count=1){
  Move-To $x $y
  $down = if($button -eq "right"){0x0008}elseif($button -eq "middle"){0x0020}else{0x0002}
  $up   = if($button -eq "right"){0x0010}elseif($button -eq "middle"){0x0040}else{0x0004}
  for($i=0;$i -lt $count;$i++){
    [GuiNative]::mouse_event($down,0,0,0,[UIntPtr]::Zero)
    Start-Sleep -Milliseconds 50
    [GuiNative]::mouse_event($up,0,0,0,[UIntPtr]::Zero)
    Start-Sleep -Milliseconds 120
  }
}
function Screenshot([string]$path){
  $b=[System.Windows.Forms.Screen]::PrimaryScreen.Bounds
  $bmp=New-Object System.Drawing.Bitmap $b.Width,$b.Height
  $g=[System.Drawing.Graphics]::FromImage($bmp)
  $g.CopyFromScreen($b.Location,[System.Drawing.Point]::Empty,$b.Size)
  $bmp.Save($path,[System.Drawing.Imaging.ImageFormat]::Png)
  $g.Dispose(); $bmp.Dispose()
  Write-Output ("{0}x{1} -> {2}" -f $b.Width,$b.Height,$path)
}
switch($Action.ToLower()){
  "screenshot" { Screenshot $Arg1 }
  "click" { Click-At ([int]$Arg1) ([int]$Arg2) "left" 1 }
  "dblclick" { Click-At ([int]$Arg1) ([int]$Arg2) "left" 2 }
  "rclick" { Click-At ([int]$Arg1) ([int]$Arg2) "right" 1 }
  "movemouse" { Move-To ([int]$Arg1) ([int]$Arg2) }
  "drag" {
    [int]$x1=$Arg1; [int]$y1=$Arg2; $parts=$Arg3.Split(","); [int]$x2=$parts[0]; [int]$y2=$parts[1]
    Move-To $x1 $y1
    [GuiNative]::mouse_event(0x0002,0,0,0,[UIntPtr]::Zero)
    for($i=1;$i -le 20;$i++){
      $x=[int]($x1 + ($x2-$x1)*$i/20); $y=[int]($y1 + ($y2-$y1)*$i/20)
      [GuiNative]::SetCursorPos($x,$y) | Out-Null
      Start-Sleep -Milliseconds 15
    }
    [GuiNative]::mouse_event(0x0004,0,0,0,[UIntPtr]::Zero)
  }
  "scroll" {
    Move-To ([int]$Arg1) ([int]$Arg2)
    $n=[int]$Arg3
    for($i=0;$i -lt [Math]::Abs($n);$i++){
      [GuiNative]::mouse_event(0x0800,0,0,[uint32]([BitConverter]::ToUInt32([BitConverter]::GetBytes([int](120*[Math]::Sign($n))),0)),[UIntPtr]::Zero)
      Start-Sleep -Milliseconds 80
    }
  }
  "key" { Ensure-GameForeground; [System.Windows.Forms.SendKeys]::SendWait($Arg1) }
  "text" {
    Ensure-GameForeground
    $escaped = $Arg1 -replace '([+^%~(){}\[\]])','{$1}'
    [System.Windows.Forms.SendKeys]::SendWait($escaped)
  }
  "foreground" {
    $fg=[GuiNative]::GetForegroundWindow()
    $rect=New-Object GuiNative+RECT
    [GuiNative]::GetWindowRect($fg,[ref]$rect) | Out-Null
    Write-Output ("hwnd={0} rect={1},{2},{3},{4}" -f $fg,$rect.Left,$rect.Top,$rect.Right,$rect.Bottom)
  }
  "focus" {
    Ensure-GameForeground
    $p=Get-Process | Where-Object { $_.MainWindowTitle -like "*Rusted Warfare*" } | Select-Object -First 1
    $fg=[GuiNative]::GetForegroundWindow()
    $rect=New-Object GuiNative+RECT
    [GuiNative]::GetWindowRect($p.MainWindowHandle,[ref]$rect) | Out-Null
    Write-Output ("focused pid={0} hwnd={1} foreground={2} match={3} rect={4},{5},{6},{7}" -f $p.Id,$p.MainWindowHandle,$fg,($fg -eq $p.MainWindowHandle),$rect.Left,$rect.Top,$rect.Right,$rect.Bottom)
  }
  default { throw "unknown action $Action" }
}
