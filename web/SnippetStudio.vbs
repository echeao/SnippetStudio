' ============================================================================
' SnippetStudio 桌面极速无黑框原生启动器
' 核心特性：
' 1. 0 黑框：完全无控制台闪烁，静默调起
' 2. 独立 App 模式：以 Chromium --app 纯净无边框应用窗口呈现
' 3. 内存按需占用：双击即起，随关随走
' ============================================================================

Option Explicit

Dim WshShell, FSO, scriptDir, edgePath, chromePath, browserExe, appUrl, nodeExe
Set WshShell = CreateObject("WScript.Shell")
Set FSO = CreateObject("Scripting.FileSystemObject")

' 获取当前 web 目录绝对路径并切换工作区
scriptDir = FSO.GetParentFolderName(WScript.ScriptFullName)
WshShell.CurrentDirectory = scriptDir
appUrl = "http://127.0.0.1:9527"

' 1. 动态智能定位 Node.js 运行环境
nodeExe = "node.exe"
If FSO.FileExists("C:\Softwares\Program\nodejs\node.exe") Then
  nodeExe = "C:\Softwares\Program\nodejs\node.exe"
ElseIf FSO.FileExists("C:\Program Files\nodejs\node.exe") Then
  nodeExe = "C:\Program Files\nodejs\node.exe"
End If

' 2. 后台无黑框静默启动本地轻量微核 (参数 0 表示完全隐藏黑框窗口)
WshShell.Run """" & nodeExe & """ """ & scriptDir & "\scripts\desktop_server.cjs""", 0, False

' 稍微等待 300 毫秒确保本地端口平稳就绪
WScript.Sleep 300

' 3. 检测系统中可用的 Chromium 浏览器以原生 App 独立窗口模式启动
edgePath = "C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
If Not FSO.FileExists(edgePath) Then
  edgePath = "C:\Program Files\Microsoft\Edge\Application\msedge.exe"
End If

chromePath = "C:\Program Files\Google\Chrome\Application\chrome.exe"
If Not FSO.FileExists(chromePath) Then
  chromePath = "C:\Program Files (x86)\Google\Chrome\Application\chrome.exe"
End If

If FSO.FileExists(edgePath) Then
  browserExe = edgePath
ElseIf FSO.FileExists(chromePath) Then
  browserExe = chromePath
Else
  browserExe = ""
End If

' 3.5 预处理视窗：彻底清除 Chromium 遗留的最大化锁定，确保 2560*1440 浮动尺寸绝对生效
WshShell.Run """" & nodeExe & """ """ & scriptDir & "\scripts\prepare_desktop_window.cjs""", 0, True

' 4. 启动独立应用视窗 (强制指定 2560*1440 黄金初始分辨率，并利用独立 Profile 解耦日常 Edge 进程)
If browserExe <> "" Then
  Dim profileDir
  profileDir = scriptDir & "\.desktop_profile"
  ' 以独立的本地桌面软件形态呈现 (无地址栏、无多余标签页、开启 Window Controls Overlay 一体化沉浸顶栏，精准初始化为等效物理 2K 浮窗 1720*980 居中)
  WshShell.Run """" & browserExe & """ --app=""" & appUrl & "?desktop=true"" --user-data-dir=""" & profileDir & """ --window-size=1720,980 --window-position=420,200 --enable-features=WindowControlsOverlay", 1, False
Else
  ' 兜底调用系统默认浏览器
  WshShell.Run appUrl, 1, False
End If
