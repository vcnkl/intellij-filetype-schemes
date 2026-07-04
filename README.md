# File Type Schemes

A JetBrains plugin that lets you pick a different editor theme for each file type. Theme overrides are only applied to the editor of mapped file types.

## Install

```sh
wget -qO- https://raw.githubusercontent.com/vcnkl/intellij-filetype-schemes/main/install.sh | sh
```

## Usage

Open `Settings | Appearance & Behavior | File Type Schemes`. Use the `+` button to add a row, pick a file type from the first dropdown and a color scheme from the second, then apply. Mapped file types immediately switch to the chosen theme. Unmapped file types default to your project's default theme.

## Development

Requires JDK 17

Test:   
`./gradlew test`

Build:  
`./gradlew buildPlugin`
