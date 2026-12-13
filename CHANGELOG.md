# intellij-runescript Changelog

## [Unreleased]

- Highlight parameter names, control tags, and formats while keeping display tags intact
- Rename string parameters within their literal, find usages, and show their type and assignment on hover
- Recover missing Neptune modules after IntelliJ has restored the saved project model
- Fall back to the IDE runtime when a saved Neptune JVM is unavailable so linked projects can still load
- Parse and highlight Neptune parameterized strings, complete tags and parameter names, and type-check embedded expressions
- Support Neptune's long array feature in declarations, completion, and array commands

## [1.10.1] - 2026-11-05

- Restore linked Neptune projects automatically after plugin updates
- Fix Neptune imports failing on IntelliJ IDEA 2026.3 due to an incomplete worker classpath
- Add a Reload Neptune Project action under Tools > Neptune

## [1.10.0] - 2026-11-04

- Update to IntelliJ IDEA 2026.3
- Sync RuneScript grammar, triggers, command handlers, and compiler feature flags with Neptune
- Add Change Signature, Safe Delete, Extract Procedure, Inline Local, Move Script, and call hierarchy support
- Add smart-enter, surround-with, unwrap, statement movement, and control-flow intentions
- Add RSDoc generation, completion, validation, and automatic tag maintenance
- Add script previews, Code Vision, VCS authorship, usage classification, and Copy Reference support
- Add structural search, script rearrangement, semantic selection, and script separators
- Improve Neptune project discovery, linking, toolchain configuration, caching, and type-analysis performance

## [1.9.3] - 2026-07-24

- Update to IntelliJ 2026.2
- Fix automatic Neptune reimport when `neptune.toml` changes
- Remove deprecated and internal IntelliJ Platform API usage

## [1.9.2] - 2026-03-29

- Remove internal api usage

## [1.9.1] - 2026-03-26

- Fix trailing EOL comments parsing
- Update to IntelliJ 2026.1
- Fix build output not displaying errors correctly

## [1.9.0] - 2026-01-28

- Add floating toolbar support.
- Add introduce variable refactoring.
- Improve code formatting and make it more configurable.
- Allow parameter info to work for other than gosub.
- Add auto-completion for keywords, local variables, procs and commands.
- Redo type checking to be based on Neptune instead.
- Improve symbol files detection to allow multiple directories with nesting.
- Update to support IntellIJ 2025.3.
-

## [1.8.1] - 2025-08-18

- Updated to support IntelliJ 2025.2.

## [1.8.0] - 2025-04-17

- Add breadcrumbs and sticky lines support
- Add support for IntelliJ 2025.
- Add support for optional boolean argument in cc_create
- Update types and trigger names to match the latest decompiler output
- Add prefix and postfix expression support
- Allow the "varp" type to be referenced
- Disallow "+" and "-" to be part of identifiers

## [1.7.1] - 2025-01-12

### Changed

- Update required IntelliJ version to 2024.3.

## [1.7.0] - 2024-12-16

### Added

- Add an inspection for checking duplicate local variables and parameters.
- Add conflicts detecting for local variables and parameters.

### Fixed

- Fix project opening not working as expected in IntelliJ 2023 builds.
- Fix name validation when renaming symbols.

### Changed

- Do not apply spell checking inspection for RuneScript keywords.

## [1.6.0] - 2024-08-30

### Added

- Support for "shiftop" variant types.
- Icons for cs2 and sym files.
- Import functionality for Neptune modules.
- Local/system settings to manage launcher JRE and Neptune home.
- Icons for script declarations.
- Support for varclan and varclansetting.
- Trigger support for shiftop and onclick variants.
- Support for "midi" type.
- Add "Goto Script" tab to the "Find Action" window. 

### Changed

- Reworked project model, removing the old SDK model.
- Updated to IntelliJ 2024.2.
- Allowed empty lines in sym files.
- Symbols can now be resolved from sub directories.
- Allow for clientscript/command to be looked up in "Search Everywhere".
- Fixed namedobj vs obj when type checking multiple args.
- Allow '<' to be escaped in string literals.
- Only search within the same module when looking up symbols.

## [1.5.1] - 2024-04-15

### Added

- Add inspection and quick fix for unused local variables.
- Add varchook to valid types.
- Implement support for enum_getreverseindex command.

### Changed

- Update to IntelliJ 2024.1.

## [1.5.0] - 2023-11-27

### Added

- Add support for `long` numeric type.
- Add `stylesheet` to the valid types list.
- Add type checking for arithmetic operators.

## [1.4.1] - 2023-10-16

### Fixed

- Fix documentation for empty scripts.
- Fix local variables find usages.

## [1.4.0] - 2023-10-15

### Added

- Add documentation support based on the KDoc.

### Fixed

- Fix regular expressions not being allowed in hook transmits list.
- Fix invalid symbol file inspection reporting an error for "commands.sym".
- Fix "Create procedure" placement of script.
- Fix switch statements indentation when formatting.
- Fix type checking for variable assignments.
- Fix renaming for config/sym references.

### Changed

- Inspections that require symbols will no longer run on files outside the project.
- Update the file extension for commands from ".op" to ".cs2".
- Improve the handling and parsing of block comments.
- Add line indentation support to the formatter.
- Improve renaming support for script references.

## [1.3.0] - 2023-08-30

### Added

- Add a formatter option for space around commas in return lists.
- Add a formatter option for space within return list parenthesis.
- Add error recovery for statements.
- Add support for parsing empty statements.
- Add an inspection for missing script symbols.
- Add clientscript.sym to valid symbol file types.

### Changed

- The build window will now display internal compiler errors as well.
- The build system will now save all documents automatically upon building.

### Fixed

- Fix a bug with script block indentation.
- Fix missing indentation for file block.
- Fix type checking for expression lists.
- Fix type checking when there is a type error.
- Fix type checking for varbit game variables.
- Fix parsing trailing tabs in .sym file format.
- Fix bundled custom dictionary loading.

## [1.2.0] - 2023-08-18

### Added

- Support for basic spell checking and custom dictionary.
- Support for specific parameter types in triggers.
- Support for game variable type checking/refactoring/find usages.
- Support for constant type checking/refactoring/find usages.

### Changed

- Fix issue with symbol file type inspection using outdated types.

## [1.1.0] - 2023-08-11

### Added

- Support for injecting languages into string literals.
- Support for parsing hooks from string literals. 
- The plugin now has an icon instead of the default.

### Changed

- The new file action no longer shows on top of everything else.

[Unreleased]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.10.1...HEAD
[1.10.1]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.10.0...v1.10.1
[1.10.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.9.3...v1.10.0
[1.9.3]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.9.2...v1.9.3
[1.9.2]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.9.1...v1.9.2
[1.9.1]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.9.0...v1.9.1
[1.9.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.8.1...v1.9.0
[1.8.1]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.8.0...v1.8.1
[1.8.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.7.1...v1.8.0
[1.7.1]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.7.0...v1.7.1
[1.7.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.6.0...v1.7.0
[1.6.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.5.1...v1.6.0
[1.5.1]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.5.0...v1.5.1
[1.5.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.4.1...v1.5.0
[1.4.1]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.4.0...v1.4.1
[1.4.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.3.0...v1.4.0
[1.3.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/waleedyaseen/intellij-runescript/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/waleedyaseen/intellij-runescript/commits/v1.1.0
