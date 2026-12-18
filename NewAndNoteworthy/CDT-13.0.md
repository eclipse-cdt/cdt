# Release Notes and New & Noteworthy page

This is the New & Noteworthy page for CDT 12.8 which is part of Eclipse 2027-03 Simultaneous Release

In addition to changes in CDT's own repo, please see the [changelog of CDT LSP](https://github.com/eclipse-cdt/cdt-lsp/blob/main/CHANGELOG.md).

---

# Release Notes

## Java 25

Jave 25 is now required to build and run Eclipse CDT. See https://github.com/eclipse-cdt/cdt/issues/1535

## Link the Launch Bar with the selection

[See Issue #1528](https://github.com/eclipse-cdt/cdt/issues/1528)

The Launch Bar can now follow the project you are working on, in the same way as the MBS build button.
Press the new **Link with Selection** button, next to the launch configuration selector, then select a project, folder, file or C/C++ element in a view such as **Project Explorer**, **C/C++ Projects** or **Package Explorer**, or click in an editor, and the Launch Bar switches to that project.
The launch target and launch mode last used with that project are selected again.

![Link with Selection button](images/CDT-13.0-launchbar-link-with-selection.png)

Linking is off by default.
It can also be turned on or off in **Window → Preferences → Run/Debug → Launching → Launch Bar**, or with the **Toggle Launch Bar Link with Selection** command.
See [Using the Launch Bar](https://github.com/eclipse-cdt/cdt/blob/main/doc/org.eclipse.cdt.doc.user/src/getting_started/cbs_launchbar.adoc) for details.


# API Changes, current and planned

## Breaking API changes

Please see [CHANGELOG-API](CHANGELOG-API.md) for details on the breaking API changes in this release as well as future planned API changes.

### DSF UI no longer uses ICU4J

`org.eclipse.cdt.dsf.ui` now formats labels with `java.text.MessageFormat` instead of ICU4J, and the `MessageFormat` methods of `LabelText` changed their signature accordingly.
Extenders providing their own label format patterns may need to adjust them: a single apostrophe now starts quoted text, and on Java 17 and 21 a `#` inside a `choice` sub-pattern must be quoted as `'#'`.
See [CHANGELOG-API](CHANGELOG-API.md#dsf-ui-no-longer-uses-icu4j-for-message-formatting) for details.

# Noteworthy Issues and Pull Requests

See [Noteworthy issues and PRs](https://github.com/eclipse-cdt/cdt/issues?q=is%3Aclosed+label%3Anoteworthy+milestone%3A12.8.0) for this release in the issue/PR tracker.

# Bugs Fixed in this Release

See GitHub milestone for CDT [![12.8.0](https://img.shields.io/github/milestones/issues-total/eclipse-cdt/cdt/26)](https://github.com/eclipse-cdt/cdt/milestone/26?closed=1) and CDT LSP [![3.9.0](https://img.shields.io/github/milestones/issues-total/eclipse-cdt/cdt-lsp/13)](https://github.com/eclipse-cdt/cdt-lsp/milestone/13?closed=1)
