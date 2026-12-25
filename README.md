# Weave 2.0

One library (`weave/`) and one small app (`app/`), in a Gradle project of their own. The modules outside `v2/` are
Weave 0.5 and are not changed by anything here. The user's picks are in `../design/PICKS.md`.

**The idea:** a thin line carries the design, and the star marks what is on, done or next. The star is old gold.

- **Light** only comes off a line or the star. **Glass** is only for things you touch or that float over content.
- Glass you touch is a gradient and an edge. Glass that floats also blurs what is behind it, from Android 12. Below
  that it is solid, so it always reads.
- Colour is only for meaning. Nothing swings past where it stops, and nothing loops unless something is working.

| File | What is in it |
|---|---|
| `Theme.kt` | `WeaveTheme`, `Weave.colors/type/space/motion`, `WeaveText`, haptics |
| `Icons.kt` | `weaveIcon` (makes one from a path), `WeaveIcons`, `WeaveIcon`, `WeaveIconButton` |
| `Light.kt` | the two materials: pools, halos, the star, beams, `weaveFloatingGlass`, `weaveBackdrop` |
| `Controls.kt` | `WeaveButton`, `WeaveCheck`, `WeaveSwitchRow`, `WeaveViewSwitcher`, `WeaveFilterTag` |
| `TextField.kt` | `WeaveTextField`, `WeavePasswordField`, `weaveStrength`, and `WeaveInlineField` for text changed where it stands |
| `Search.kt` | `WeaveSearch`, `WeaveSearchResult`, `weaveBestMatches` |
| `Amounts.kt` | `WeaveStepper` for a small number, `WeaveSlider` for a long range |
| `Pickers.kt` | `WeaveDatePicker`, `WeaveQuickDay`, `WeaveTimePicker` |
| `Timeline.kt` | `WeaveTimelineRow`. Holding it opens its `actions` on the line; holding never does anything by itself. `alert` is what is wrong with it, in red; `selected` is for picking several, and `rank` numbers them where their order counts |
| `Ends.kt` | The two ends of that line: `WeaveLineBehind`, what is done folded into one stop, and `WeaveLineAhead`, dashes and a plus to go on with it |
| `Order.kt` | `WeaveOrder`, `WeaveOrderRow`: hold a row, then drag it to its new place. `grip` adds a grip that moves it at once, for a list whose order is the point. Around a `WeaveSwipeRow` |
| `Swipe.kt` | `WeaveSwipeRow`, `WeaveSwipe`. Around a `WeaveNoticeSlot`, never inside one. Nothing swiped may be beyond undoing |
| `Rows.kt` | `WeaveRow`, `WeaveSectionHeader`, `WeaveChoice`, `WeaveLoadingRows` |
| `Screen.kt` | `WeavePage`, `WeaveNavBar`, `WeaveSelectionBar` for what is done to several rows at once, and `Modifier.weaveItem`, Weave's motion for list items |
| `Overlays.kt` | `WeaveSheet`, `WeaveFullSheet`, `WeaveFoot`, `WeaveDialog` |
| `Stage.kt` | `WeaveStage` fills the screen, and `WeaveInFront` opens a sheet over all of it from any page or row inside |
| `Steps.kt` | `WeaveStep`, a step written in place, and `WeaveAddField` for the next one |
| `Menu.kt` | `WeaveMenuState`, `WeaveMenuButton`, `WeaveMenuHost`, `WeaveMenuItem` |
| `Sentence.kt` | `WeaveSentence`, `WeaveBlank` |
| `Words.kt` | Words to press: `WeaveProse` says what something is, and `WeaveAnswerBar` rises with `WeaveAnswer`s for the word tapped; `WeaveWord` |
| `Places.kt` | A horizon to choose from: `WeavePlaces` (stages, steps), `WeaveWeekdays`, `WeaveQuestions` |
| `Branches.kt` | A line down a page: `WeaveStop`, `WeaveBranch` off it, `WeaveTwig` off that, and `WeaveFork` for answers |
| `Days.kt` | Time without a grid: `weaveAgenda`, `WeaveMonthHeader`, `WeaveFreeDays`, `WeaveFarDatePicker` |
| `Hues.kt` | `WeaveHue`, the eight colours a project can have, and `WeaveHuePicker` |
| `Progress.kt` | `WeaveHorizon`, `WeaveRing` |
| `Trouble.kt` | `WeaveBanner` for what is true for now, `WeaveErrorPage` for a page that could not load |
| `Feedback.kt` | `WeaveEmptyState`, and the notice: `WeaveNoticeState`, `WeaveNoticeSlot`, `WeaveNoticeHost` |

**The notice** happens in place: wrap a list item in `WeaveNoticeSlot`, keep the item while `notices.holds(key)`, and
put one `WeaveNoticeHost` last on the screen. The host floats the same notice when the row is out of sight.

**A screen** is a box that fills the window. First the content, in a box with `weaveBackdrop`: a `WeavePage`, with the
`WeaveNavBar` over it. Then, outside that box, what floats: `WeaveNoticeHost`, `WeaveMenuHost`, sheets, dialogs. Give
them all the same backdrop. It is what their glass blurs, and what a screen reader skips while a sheet is open. Sheets
and dialogs stay in the composition, and `open` alone opens and closes them. In an app with many pages, let a `WeaveStage`
be that box, and each page open its own sheets with `WeaveInFront`. `app/` does all of this in `MainActivity.kt` and `Over.kt`.

**Check:** `v2/check.sh`. **Look:** `~/workspace/kit/scripts/emu launch v2/app/build/outputs/apk/release/app-release.apk`.
Judge motion on that release build. Parts › Look switches dark. The tests and apksim both run on desktop Java, so what
only Android refuses shows up first on the phone: `check.sh` looks for the one kind that got through (a bare `}` in a
regex). Add the next one there.

**To the phone:** commit, push, then `v2/publish.sh 2.0-round5`. CI tests, builds and signs the demo app, and the script
puts it in a release of the private repo `weave2-demo`, which Parcel follows. It has its own repo because Parcel follows
one app per repo, and this one is already the 0.5 catalog.

**As a package:** an app gets the library from GitHub Packages as `com.muthukumar.weave:weave2`. To release one, raise
`weave2.version` in `gradle.properties`, commit, push, then push the tag `weave2-lib-v<version>`. While an app and Weave
change together, the app can build it from here instead: Northstar does with `weave2.local=true` in `local.properties`.

The package is `com.muthukumar.weave2`, so an app can hold both versions while it moves over.
