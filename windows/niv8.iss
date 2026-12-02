; NIV8 (Нивейт) — установщик для Windows. Собирается на GitHub: .github/workflows/build-windows.yml
; Ставится в профиль пользователя (без прав администратора), объекты — у каждого пользователя свои («Документы\NIV8»).
; Создано: Claude & Denis.
#ifndef AppVer
  #define AppVer "0.0"
#endif

[Setup]
AppId={{77D33090-1015-44A4-9DDF-2DC86CA71359}
AppName=NIV8
AppVersion={#AppVer}
AppVerName=NIV8 {#AppVer}
AppPublisher=Claude & Denis
AppComments=NIV8 (Нивейт) — расчёт асфальтовых работ
AppPublisherURL=https://github.com/denisreally234-blip/niv8
DefaultDirName={localappdata}\Programs\NIV8
DisableDirPage=yes
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
UsedUserAreasWarning=no
OutputDir=out
OutputBaseFilename=NIV8-Setup
SetupIconFile=niv8.ico
UninstallDisplayIcon={app}\niv8.ico
UninstallDisplayName=NIV8 (Нивейт)
Compression=lzma2/max
SolidCompression=yes
WizardStyle=modern
CloseApplications=yes
RestartApplications=no
ShowLanguageDialog=no
LanguageDetectionMethod=uilanguage
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0
VersionInfoVersion={#AppVer}.0.0
VersionInfoProductName=NIV8
VersionInfoProductVersion={#AppVer}
VersionInfoCompany=Claude & Denis
VersionInfoDescription=NIV8 — установка

[Languages]
Name: "ru"; MessagesFile: "compiler:Languages\Russian.isl"
Name: "uk"; MessagesFile: "compiler:Languages\Ukrainian.isl"
Name: "en"; MessagesFile: "compiler:Default.isl"

[Messages]
ru.FinishedLabel=NIV8 установлена: она в меню «Пуск» и на рабочем столе.%n%nОбъекты у каждого пользователя свои и хранятся только на этом компьютере — в папке «Документы\NIV8» или в той, которую вы выберете при первом запуске.
uk.FinishedLabel=NIV8 встановлено: вона в меню «Пуск» і на робочому столі.%n%nОб'єкти в кожного користувача свої й зберігаються лише на цьому комп'ютері — у папці «Документи\NIV8» або в тій, яку ви виберете під час першого запуску.
en.FinishedLabel=NIV8 is installed: find it in the Start menu and on the desktop.%n%nEvery user has their own projects, stored only on this computer — in “Documents\NIV8” or in the folder you choose on first start.

[CustomMessages]
ru.DeskIcon=Ярлык на рабочем столе
uk.DeskIcon=Ярлик на робочому столі
en.DeskIcon=Desktop shortcut
ru.RunApp=Запустить NIV8
uk.RunApp=Запустити NIV8
en.RunApp=Start NIV8
ru.AppNote=NIV8 — расчёт асфальтовых работ
uk.AppNote=NIV8 — розрахунок асфальтових робіт
en.AppNote=NIV8 — asphalt work estimates

[Tasks]
Name: "desktopicon"; Description: "{cm:DeskIcon}"

[Files]
Source: "build\python\*"; DestDir: "{app}\python"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "main.py"; DestDir: "{app}"; Flags: ignoreversion
Source: "niv8.ico"; DestDir: "{app}"; Flags: ignoreversion
Source: "niv8_installed.txt"; DestDir: "{app}"; Flags: ignoreversion

[InstallDelete]
; старые файлы Python прежней версии (новая версия может прийти с другим Python)
Type: filesandordirs; Name: "{app}\python"

[Icons]
Name: "{autoprograms}\NIV8"; Filename: "{app}\python\pythonw.exe"; Parameters: """{app}\main.py"" --app --installed"; WorkingDir: "{app}"; IconFilename: "{app}\niv8.ico"; Comment: "{cm:AppNote}"
Name: "{autodesktop}\NIV8"; Filename: "{app}\python\pythonw.exe"; Parameters: """{app}\main.py"" --app --installed"; WorkingDir: "{app}"; IconFilename: "{app}\niv8.ico"; Comment: "{cm:AppNote}"; Tasks: desktopicon

[Run]
Filename: "{app}\python\pythonw.exe"; Parameters: """{app}\main.py"" --app --installed"; WorkingDir: "{app}"; Description: "{cm:RunApp}"; Flags: nowait postinstall

[UninstallRun]
Filename: "{app}\python\pythonw.exe"; Parameters: """{app}\main.py"" --quit --installed"; WorkingDir: "{app}"; Flags: runhidden waituntilterminated; RunOnceId: "StopNIV8"
