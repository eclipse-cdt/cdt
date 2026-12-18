# Manual test: Link the Launch Bar with the selection

## Overview

This document describes the manual tests for linking the Launch Bar with the selection in the workbench,
part of [issue #1528](https://github.com/eclipse-cdt/cdt/issues/1528) (Phase 1):

- [#1589](https://github.com/eclipse-cdt/cdt/issues/1589): selecting a project, or a file, folder or C/C++ element in it, in a view, or activating or clicking in an editor of a file in it, switches the Launch Bar to that project,
- [#1581](https://github.com/eclipse-cdt/cdt/issues/1581): the *Link with Selection* toolbar button, preference and command, and
- [#1590](https://github.com/eclipse-cdt/cdt/issues/1590): tests and documentation.

The tests check what the automated tests cannot: real CDT project types side by side, the Binaries and Includes
nodes of a built project, a non-CDT project, key bindings, appearance, and responsiveness.

The following automated tests also cover this behaviour. [Coverage of the #1590 test matrix](#coverage-of-the-1590-test-matrix)
shows which test covers each case.

- `org.eclipse.launchbar.ui.tests.internal.SelectionLinkerTest` (JUnit: selection and entry rules)
- `org.eclipse.launchbar.ui.tests.internal.LinkWithSelectionTest` (SWTBot: toolbar button, preference and command)
- `org.eclipse.launchbar.ui.tests.internal.SelectionLinkingTest` (SWTBot: the real Project Explorer and text editors, plain projects)
- `org.eclipse.cdt.cmake.ui.internal.tests.LaunchBarLinkingCMakeTest` (SWTBot: CMake and Core Build Makefile projects, the C/C++ Projects and Outline views, C editors, Launch Targets and launch modes)

Added:

    20261208 John Moule
    Launch Bar linking: tests and documentation
    https://github.com/eclipse-cdt/cdt/issues/1590

## Expected behaviour

A **Launch Bar entry** is the item selected in the Launch Bar middle dropdown (a launch descriptor). A project may
have more than one, for example several Java main classes.

Linking is off by default. Turning linking on or off never changes the Launch Bar by itself: nothing happens until
the next time the selection changes.

While linking is on, the Launch Bar follows the selection in the workbench window, in the same way as the MBS build
button:

- In a view, such as Project Explorer, C/C++ Projects, Package Explorer or Outline, the selection is used.
- In an editor, the file being edited is used, whatever text is selected. Activating an editor, or clicking or
  moving the cursor in it, links.

Each time the selection changes to one that resolves to a single open project:

1. If the current Launch Bar entry already belongs to the project, it is kept.
2. Otherwise the most recently used entry of the project is selected.
3. Otherwise (the project has no entry) the Launch Bar is not changed.

An entry belongs to the project its descriptor adapts to (for example a CMake or Core Build Makefile project).
An entry that adapts to no project, such as a C/C++ Application or Java Application launch configuration,
belongs to the projects of its launch configuration's mapped resources (the *Project* on its *Main* tab).

The C/C++ Projects **Includes** node and the include folders under it belong to their project, and so does a header
opened from an include folder, although it is outside the workspace.

The Launch Bar is not changed when the selection is empty, spans several projects, or contains a working set,
a closed project, or a CDT binary or archive, wherever it is shown, or anything nested under one. Views that do not
show projects, such as Console and Problems, and editors of other files outside the workspace, do not change it
either.

An entry chosen in the Launch Bar stays selected until the selection changes again, for example when you click in
an editor.

Each entry keeps its own Launch Target and launch mode, so switching entries restores them.

Linking never builds, configures, launches, or creates or changes a launch configuration.

## Prerequisites

- Eclipse CDT with this change.
- The Java development tools (JDT), for test case 2 only. JDT is installed if **File > New > Project...** has a
  **Java** folder.
  - In a runtime workbench launched from a CDT development environment, JDT is already included with the default
    plug-in selection, because the CDT target platform contains the Eclipse SDK.
  - Otherwise, for example in an Eclipse IDE for C/C++ Developers installation, open **Help > Install New Software...**,
    choose the release software site in **Work with**, for example `https://download.eclipse.org/releases/latest`,
    select **Programming Languages > Eclipse Java Development Tools**, click **Next**, accept the licence, click
    **Finish** and restart Eclipse.
- A host toolchain, CMake and Ninja, set up as in "Setup & prerequisites" in
  [the CMake manual tests](../../../cmake/org.eclipse.cdt.cmake.ui.tests/manualTests/README.md), so CDT projects can be built
  and `managed1` has an **Includes** node.
- The Launch Bar is visible: **Preferences > Run/Debug > Launching > Launch Bar > Enable the Launch Bar** is checked.
- The Project Explorer, C/C++ Projects, Outline, Console and Problems views are open.

## Setup

1. Create the following projects:
   - `cmake1`: **File > New > C/C++ Project > CMake Project**.
   - `make1`: **File > New > C/C++ Project > Make > Core Makefile Project**, with the Hello World example, so it
     has a `Makefile` that builds an executable.
   - `managed1`: **File > New > C/C++ Project > Classic C Project > Executable > Hello World ANSI C Project**
     (Managed Build). Then open **Run > Run Configurations...**, create a **C/C++ Application** configuration for
     it named `managed1 Debug`, and choose the project and its executable on the *Main* tab.
   - `java1` (test case 2 only): a Java project with two classes that have a `main` method. Run each once with
     **Run As > Java Application**, so there are two Java Application launch configurations, one per class.
   - `plain1`: **File > New > Project... > General > Project**. It has no Launch Bar entry.
   - `manyfiles` (test case 10 only): a CMake project with 500 source files in 10 folders, generated with
     [generate-many-files.cmake](generate-many-files.cmake) from this folder:

         cmake -DDIR=<workspace folder>/manyfiles -P generate-many-files.cmake

     Add `-DCOUNT=<number>` for a different number of source files. Then use
     **File > New > C/C++ Project > CMake > Empty or Existing CMake Project**, enter the project name `manyfiles`,
     uncheck **Use default location**, choose the generated folder as the **Location**, and click **Finish**.
2. Build `cmake1`, `make1` and `managed1` once, so they have a **Binaries** node in Project Explorer.
3. Make sure linking is **off** to start with: the *Link with Selection* button, just after the launch configuration
   selector, is not pressed.

## Test cases

For each test case, note the Launch Bar entry, mode and target before and after each step.
Unless stated otherwise, check after each step that the Console shows no new build, CMake configure or launch,
and that **Run > Run Configurations...** lists the same launch configurations as before.

### 1) CDT project types side by side

1. With linking off, select `make1` in Project Explorer, then choose the `cmake1` entry in the Launch Bar.
   Press the *Link with Selection* button.

   Expected: the button shows as pressed. The Launch Bar stays on `cmake1`, although `make1` is selected in
   Project Explorer, because turning linking on does not change the Launch Bar.

2. In Project Explorer, select `cmake1`, then `make1`, then `managed1`, then `cmake1` again.

   Expected: the Launch Bar entry follows each project: `cmake1`, `make1`, `managed1 Debug`, `cmake1`.
   The target selector is hidden while `managed1 Debug` is active, because a C/C++ Application launch configuration
   does not use Launch Targets (unless **Always show the target selector** is checked in the Launch Bar preferences),
   and is shown again with the same target for `cmake1`.

3. Expand `cmake1` and select a source file, then a folder in it.

   Expected: the entry stays `cmake1`.

4. Select a source file in `make1`.

   Expected: the entry switches to `make1`.

5. Select `cmake1` and `make1` together (Ctrl+click).

   Expected: no change.

6. Select `plain1`.

   Expected: no change.

7. Close `make1` (**Close Project**). Closing it leaves it selected, so select `cmake1`, then `make1` again.

   Expected: the entry is `cmake1` after selecting `cmake1`, and stays `cmake1` when the closed `make1` is
   selected. Reopen `make1` afterwards.

### 2) A non-CDT project with two entries

1. Select `java1` in Project Explorer.

   Expected: the entry switches to the Java Application entry that was run most recently.

2. In the Launch Bar, choose the other Java Application entry. Select `cmake1`, then `java1` again.

   Expected: the entry switches to `cmake1`, then back to the Java Application entry chosen in this step,
   because it is the most recently used entry of `java1`.

3. Select a Java source file in `java1`.

   Expected: no change, because the current entry already belongs to `java1`.

4. Open the Package Explorer view (**Window > Show View > Other... > Java > Package Explorer**). Select `cmake1`,
   then a Java class in `java1`.

   Expected: the entry switches to `cmake1`, then back to the `java1` entry.

### 3) Binaries

1. Select `cmake1`. Then expand `make1` > **Binaries** and select:
   - the **Binaries** node,
   - the executable under it,
   - a source file listed under the executable (expand the executable).

   Expected: the entry stays `cmake1` for each selection.

2. Expand the folder of `make1` that contains the built executable and select the executable there.

   Expected: no change.

3. Select the `Makefile` of `make1`.

   Expected: the entry switches to `make1`.

### 4) C/C++ Projects, Includes and Outline

1. In the C/C++ Projects view, select `make1`, then a source file in `cmake1`.

   Expected: the entry switches to `make1`, then `cmake1`.

2. Expand `managed1` > **Includes** and select the **Includes** node, then an include folder under it.
   (`make1` has no **Includes** node.)

   Expected: the entry switches to `managed1 Debug` and stays there.

3. Expand the include folder and open a header, for example `stdio.h`. Activate an editor of a file in `cmake1`,
   then the header's editor again.

   Expected: the entry switches to `cmake1`, then back to `managed1 Debug`.

4. Open a source file of `managed1`. Choose the `cmake1` entry in the Launch Bar, then, in the Outline view, select
   a function.

   Expected: the Launch Bar shows `cmake1` until the function is selected, then switches to `managed1 Debug`.

### 5) Editors

1. Open a source file of `cmake1` and one of `make1`. Switch between the two editor tabs.

   Expected: the entry follows each editor: `cmake1`, `make1`, `cmake1`, ...

2. With the `cmake1` editor active, choose the `make1` entry in the Launch Bar.

   Expected: the Launch Bar shows `make1` and stays on it.

3. Click in the `cmake1` editor, or press an arrow key in it.

   Expected: the entry switches back to `cmake1`.

4. Select some text in the `cmake1` editor.

   Expected: no change.

5. Open a file of `plain1` and click in it.

   Expected: no change, because `plain1` has no entry.

6. Split the editor area (**Window > Editor > Toggle Split Editor**), or drag an editor to a new window, and click
   between editors of `cmake1` and `make1`.

   Expected: the entry follows the editor you click in.

### 6) Views and files that leave the Launch Bar unchanged

1. Select `cmake1`. Click in the Console view and select some text, then click in the Problems view.

   Expected: no change.

2. Open a file outside the workspace with **File > Open File...**, and click in it.

   Expected: no change.

### 7) Launch Targets and launch modes

Note: the **Local** target supports the **Run** and **Debug** modes. A Generic Target supports **Run** only, so when
a Generic Target is selected the mode selector offers only **Run**.

1. Create two Generic Targets: in the Launch Bar target selector, choose **New Launch Target... > Generic Target**,
   and create `generic1` and then `generic2`. Only the **Name** is needed: CMake and Core Build Makefile projects
   support every Generic Target. These tests do not build or launch on the Generic Targets.

   Expected: each new target becomes the active target of the current entry. This is existing Launch Bar
   behaviour. An entry remembers a target only when its target changes while the entry is active.
2. Select `cmake1`, and in the Launch Bar choose target `generic1`. The mode is **Run**.
   Select `make1`, and choose target **Local** and mode **Debug**.
3. Select `cmake1`, then `make1`, then `cmake1`.

   Expected: `cmake1` with **Run** and `generic1`; `make1` with **Debug** and **Local**; then `cmake1` with **Run**
   and `generic1` again. Each entry restores its own target and mode, and the mode changes with it.

4. Select `make1`. Choose `generic1` in the target selector, click the edit button next to it and click **Delete**,
   then choose **Local** again. Select `cmake1`.

   Expected: `cmake1` gets `generic2`, because its remembered target `generic1` no longer exists. The Launch Bar then
   picks the last target in its list that supports the entry, which is normally the most recently added one.

### 8) Toolbar button, preference and key binding stay in sync

1. Open **Preferences > Run/Debug > Launching > Launch Bar**.

   Expected: **Link Launch Bar with selection** is checked, matching the pressed button.
   Hovering over it shows a tooltip explaining the option.

2. Uncheck it and click **Apply and Close**.

   Expected: the button is no longer pressed. Selecting `make1` then `cmake1`, or switching editors, does not change
   the Launch Bar.

3. Open **Preferences > General > Keys**, find **Toggle Launch Bar Link with Selection**, give it a key
   binding, for example `Ctrl+Alt+L`, and click **Apply and Close**. Press the key binding.

   Expected: the button is pressed, and the preference page checkbox is checked when reopened.

4. Press the key binding again, then click the button.

   Expected: the button is first released, then pressed again, and the preference follows each time.

5. Restart Eclipse.

   Expected: the button is still pressed, and linking works.

6. Uncheck **Preferences > Run/Debug > Launching > Launch Bar > Enable the Launch Bar** and click **Apply and Close**.
   Select `make1`, then `cmake1`.

   Expected: the Launch Bar is hidden, and nothing else happens. Re-enable the Launch Bar afterwards.

### 9) Appearance

Check the *Link with Selection* button, both pressed and not pressed, and its tooltip:

1. In the light theme at 100% display scaling.
2. In the dark theme (**Preferences > General > Appearance > Theme > Dark**, then restart).
3. At 200% display scaling (change the OS display scaling, then restart Eclipse).

Expected: the button sits just after the launch configuration selector and its edit button, before the "on" label
of the target selector. It is the same size as the Build, Run and Stop buttons. The icon is sharp, and its pressed
state is clearly visible. The tooltip reads
"Link with Selection - Launch Bar follows the project of the selection".

### 10) Responsiveness

1. In Project Explorer, expand `manyfiles` and its `src` folders, and select the first source file.
2. Hold the Down arrow key to move through the files. Then use the Up and Down arrow keys to move between `manyfiles`
   and `cmake1`.
3. Open a long source file of `manyfiles` and hold the Down arrow key in the editor.
4. Turn linking off and repeat steps 2 and 3.

Expected: moving through the files and the editor is no slower with linking on than with linking off, and with
linking on the Launch Bar ends on the entry of the last selected project.

## Coverage of the #1590 test matrix

Each case in the [#1590](https://github.com/eclipse-cdt/cdt/issues/1590) test matrix, the automated tests that
cover it, and the manual test cases above that check it.
`SelectionLinkerTest` and `LinkWithSelectionTest` are abbreviated to *Linker* and *Toggle*.
*Linking* is `SelectionLinkingTest` and *CMake* is `LaunchBarLinkingCMakeTest`.

**Project types**

| # | Case | Automated | Manual |
|---|---|---|---|
| P1 | CMake (Core Build) | CMake | 1, 4, 5, 7 |
| P2 | Core Build Makefile | CMake | 1, 4, 5, 7 |
| P3 | Managed Build with a C/C++ Application launch configuration | Linker `descriptorBelongsToProjectThroughMappedResources` (the mechanism) | 1, 4 |
| P4 | Project with two entries | Linker `mostRecentlyUsedDescriptorOfProjectIsChosen`, `activeDescriptorOfSelectedProjectIsKept`; Linking | 2 (Java) |
| P5 | Project with no entry | Linker `projectWithoutDescriptorLeavesLaunchBarUnchanged`; Linking | 1, 5 |

**Selections and project states**

| # | Case | Automated | Manual |
|---|---|---|---|
| S1 | Project root | Linker `projectFolderAndFileSwitchToTheirProject`, `selectionUpdatesLaunchBarWhenLinkingIsOn`; Linking; CMake | 1 |
| S2 | Folder or file in the project | Linker `projectFolderAndFileSwitchToTheirProject`; Linking | 1 |
| S3 | Several resources in one project | Linker `severalResourcesInOneProjectSwitchToThatProject`; Linking | – |
| S4 | Resources from two projects | Linker `selectionSpanningProjectsIsIgnored`; Linking | 1 |
| S5 | Closed project | Linker `closedProjectIsIgnored`, `closedNestedProjectIsIgnored`; Linking | 1 |
| S6 | Element under Binaries or Archives | Linker `binaryElementsAreIgnored`, `elementNestedUnderBinaryIsIgnored` | 3 |
| S7 | Working set, or empty selection | Linker `workingSetIsIgnored`, `emptySelectionIsIgnored`, `workspaceRootIsIgnored`, `elementWithoutProjectIsIgnored`; Linking (empty selection) | – |
| S8 | Moving between files in the same project | Linker `activeDescriptorOfSelectedProjectIsKept`; Linking (no change and no repeated events) | 1, 2, 10 |
| S9 | Project with no entry | As P5 | 1, 5 |
| S10 | Linking off | Linker `linkingIsOffByDefault`, `turningLinkingOffStopsUpdates`; Linking | 8 |
| S11 | Linking turned on | Linker `turningLinkingOnDoesNotChangeLaunchBar`; Linking | 1 |

**Views and editors**

| Case | Automated | Manual |
|---|---|---|
| C/C++ Projects view | CMake `selectingInCProjectsViewSwitchesEntry` | 4 |
| Package Explorer view | – (same selection mechanism as Project Explorer) | 2 |
| C/C++ elements, such as a function in a file | Linker `cdtElementOfProjectSwitchesToIt`; CMake `selectingInOutlineSwitchesEntry` | 4 |
| Includes node, include folders and headers opened from them | Linker `includesNodeSwitchesToItsProject`, `elementUnderIncludesSwitchesToItsProject`, `cdtElementOutsideWorkspaceSwitchesToItsProject`, `editorOfHeaderFromIncludeFolderSwitchesToItsProject`; CMake `selectingIncludesInCProjectsViewSwitchesEntry` (needs a toolchain) | 4 |
| Activating editors of different projects | Linker `editorSwitchesToProjectOfItsFile`, `editorWithEmptySelectionSwitchesToProjectOfItsFile`; Linking `activatingEditorsOfTwoProjectsSwitchesEntry`; CMake `activatingCEditorsOfTwoProjectsSwitchesEntry` | 5 |
| Entry chosen in the Launch Bar stays until the selection changes | Linker `selectionAfterChoosingInLaunchBarLinksAgain`; Linking `entryChosenInLaunchBarStaysUntilCaretMoves`, `reactivatingProjectExplorerLinksToItsSelection` | 5 |
| Console and Problems views | Linker `textSelectionOfViewIsIgnored`; Linking `consoleAndProblemsViewsLeaveLaunchBarUnchanged` | 6 |
| Editor of a file outside the workspace | Linker `editorOfFileOutsideWorkspaceIsIgnored`; Linking `editorOfFileOutsideWorkspaceLeavesLaunchBarUnchanged` | 6 |

**Launch Targets**

| # | Case | Automated | Manual |
|---|---|---|---|
| T1 | Local only | CMake | – |
| T2 | A remembers Local, B remembers Generic | CMake | 7 |
| T3 | A remembers Generic 1, B remembers Generic 2 | CMake | – |
| T4 | B has never had a target chosen | CMake | – |
| T5 | B's remembered target was deleted | CMake | 7 |
| T6 | Target selector hidden: the Launch Bar hides it for an entry whose type does not support targets, such as a C/C++ Application launch configuration, rather than when there is a single target | CMake | 1 (`managed1 Debug`) |

**Launch modes**

| # | Case | Automated | Manual |
|---|---|---|---|
| M1 | A remembers Run, B remembers Debug | CMake | 7 |
| M2 | B has never had a mode chosen | CMake | – |
| M3 | B does not support the current mode | CMake (Debug on Local, then an entry on a Generic Target, which supports Run only) | – |

**No side effects**

| Case | Automated | Manual |
|---|---|---|
| No build, CMake configure or launch is started | Linking; CMake | All |
| No launch configuration is created or changed | Linking; CMake | All |

**UI and preference**

| Case | Automated | Manual |
|---|---|---|
| Toolbar button, preference and command stay in sync | Toggle `buttonFollowsPreference`, `clickingButtonTogglesPreference`, `commandTogglesPreference`, `preferencePageCheckboxSetsPreference`, `toggleSavesPreference` | 8 |
| Button position, size and default | Toggle `linkingIsOffByDefault`, `buttonFollowsLaunchConfigurationSelector`, `buttonIsSameSizeAsStopButton` | 9 |
| With the Launch Bar disabled, there is no linking | Linking `noLinkingWhileLaunchBarIsDisabled` | 8 |

**#1590 manual test checklist**

| Item | Manual |
|---|---|
| CMake, Core Build Makefile and Managed Build projects in the same workspace | 1 |
| A non-CDT project with Launch Bar entries follows the entry rules | 2 |
| Selecting under the Binaries node of a built CDT project leaves the Launch Bar unchanged | 3 |
| Toolbar button, preference and key binding stay in sync | 8 |
| Icon and tooltip at 100% and 200% scaling and in the dark theme | 9 |
| Keyboard navigation through many files causes no visible lag | 10 |

## Test results

| Test case | Windows | Linux | macOS |
|---|---|---|---|
| 1) CDT project types side by side | | | |
| 2) A non-CDT project with two entries | | | |
| 3) Binaries | | | |
| 4) C/C++ Projects, Includes and Outline | | | |
| 5) Editors | | | |
| 6) Views and files that leave the Launch Bar unchanged | | | |
| 7) Launch Targets and launch modes | | | |
| 8) Toolbar button, preference and key binding stay in sync | | | |
| 9) Appearance | | | |
| 10) Responsiveness | | | |
