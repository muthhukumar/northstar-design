# Northstar design system

The Compose design system of the Northstar app: one library (`northstar/`), and one small app (`app/`) that shows every
part of it in every state. It builds on Compose foundation, with no Material. It was called Weave 2.0 until 26 December
2026, when it left the Weave repo; Weave is a separate system and nothing here depends on it.

Every look here was picked by its owner from drawn variants: the picks are in `design/PICKS.md`, and the pages they were picked
from in `design/lab/`. It is made for one app and published as it is: use what you like, but expect names to change.

**The idea:** a thin line carries the design, and the star marks what is on, done or next. The star is old gold.

- **Light** only comes off a line or the star. **Glass** is only for things you touch or that float over content.
- Glass you touch is a gradient and an edge. Glass that floats also blurs what is behind it, from Android 12. Below
  that it is solid, so it always reads.
- Colour is only for meaning. Nothing swings past where it stops, and nothing loops unless something is working.

| File | What is in it |
|---|---|
| `Theme.kt` | `NorthstarTheme`, `Northstar.colors/type/space/motion`, `NorthstarText`, haptics |
| `Icons.kt` | `northstarIcon` (makes one from a path), `NorthstarIcons`, `NorthstarIcon`, `NorthstarIconButton` |
| `Light.kt` | the two materials: pools, halos, the star, beams, `northstarFloatingGlass`, `northstarBackdrop` |
| `Controls.kt` | `NorthstarButton`, `NorthstarCheck`, `NorthstarSwitchRow`, `NorthstarViewSwitcher`, `NorthstarFilterTag` |
| `TextField.kt` | `NorthstarTextField`, `NorthstarPasswordField`, `northstarStrength`, and `NorthstarInlineField` for text changed where it stands |
| `Search.kt` | `NorthstarSearch`, `NorthstarSearchResult`, `northstarBestMatches` |
| `Amounts.kt` | `NorthstarStepper` for a small number, `NorthstarSlider` for a long range |
| `Pickers.kt` | `NorthstarDatePicker`, `NorthstarQuickDay`, `NorthstarTimePicker` |
| `Timeline.kt` | `NorthstarTimelineRow`. Holding it opens its `actions` on the line; holding never does anything by itself. `alert` is what is wrong with it, in red; `selected` is for picking several, and `rank` numbers them where their order counts |
| `Ends.kt` | The two ends of that line: `NorthstarLineBehind`, what is done folded into one stop, and `NorthstarLineAhead`, dashes and a plus to go on with it |
| `Order.kt` | `NorthstarOrder`, `NorthstarOrderRow`: hold a row, then drag it to its new place. `grip` adds a grip that moves it at once, for a list whose order is the point. Around a `NorthstarSwipeRow` |
| `Swipe.kt` | `NorthstarSwipeRow`, `NorthstarSwipe`. Around a `NorthstarNoticeSlot`, never inside one. Nothing swiped may be beyond undoing |
| `Rows.kt` | `NorthstarRow`, `NorthstarSectionHeader`, `NorthstarChoice`, `NorthstarLoadingRows` |
| `Screen.kt` | `NorthstarPage`, `NorthstarNavBar`, `NorthstarSelectionBar` for what is done to several rows at once, and `Modifier.northstarItem`, Northstar's motion for list items |
| `Overlays.kt` | `NorthstarSheet`, `NorthstarFullSheet`, `NorthstarFoot`, `NorthstarDialog` |
| `Stage.kt` | `NorthstarStage` fills the screen, and `NorthstarInFront` opens a sheet over all of it from any page or row inside |
| `Steps.kt` | `NorthstarStep`, a step written in place, and `NorthstarAddField` for the next one |
| `Menu.kt` | `NorthstarMenuState`, `NorthstarMenuButton`, `NorthstarMenuHost`, `NorthstarMenuItem` |
| `Sentence.kt` | `NorthstarSentence`, `NorthstarBlank` |
| `Words.kt` | Words to press: `NorthstarProse` says what something is, and `NorthstarAnswerBar` rises with `NorthstarAnswer`s for the word tapped; `NorthstarWord` |
| `Places.kt` | A horizon to choose from: `NorthstarPlaces` (stages, steps), `NorthstarWeekdays`, `NorthstarQuestions` |
| `Branches.kt` | A line down a page: `NorthstarStop`, `NorthstarBranch` off it, `NorthstarTwig` off that, and `NorthstarFork` for answers |
| `Days.kt` | Time without a grid: `northstarAgenda`, `NorthstarMonthHeader`, `NorthstarFreeDays`, `NorthstarFarDatePicker` |
| `Hues.kt` | `NorthstarHue`, the eight colours a project can have, and `NorthstarHuePicker` |
| `Progress.kt` | `NorthstarHorizon`, `NorthstarRing` |
| `Figure.kt` | `NorthstarFigureHeading`, a page title with the day beside it: a star for each thing to do, joined as they get done |
| `Trouble.kt` | `NorthstarBanner` for what is true for now, `NorthstarErrorPage` for a page that could not load |
| `Feedback.kt` | `NorthstarEmptyState`, and the notice: `NorthstarNoticeState`, `NorthstarNoticeSlot`, `NorthstarNoticeHost` |

**The notice** happens in place: wrap a list item in `NorthstarNoticeSlot`, keep the item while `notices.holds(key)`, and
put one `NorthstarNoticeHost` last on the screen. The host floats the same notice when the row is out of sight.

**A screen** is a box that fills the window. First the content, in a box with `northstarBackdrop`: a `NorthstarPage`, with the
`NorthstarNavBar` over it. Then, outside that box, what floats: `NorthstarNoticeHost`, `NorthstarMenuHost`, sheets, dialogs. Give
them all the same backdrop. It is what their glass blurs, and what a screen reader skips while a sheet is open. Sheets
and dialogs stay in the composition, and `open` alone opens and closes them. In an app with many pages, let a `NorthstarStage`
be that box, and each page open its own sheets with `NorthstarInFront`. `app/` does all of this in `MainActivity.kt` and `Over.kt`.

**Check:** `./check.sh`. **Look:** install `app/build/outputs/apk/release/app-release.apk`, which the check builds.
Judge motion on that release build. Parts › Look switches dark. Then go through `design/QA.md`. The tests run
on desktop Java, so what only Android refuses shows up first on the phone: `check.sh` looks for the one kind that got
through (a bare `}` in a regex). Add the next one there.

**Tests:** `EveryPartTest` runs the accessibility rules in `testing/A11y.kt` over the whole demo app, in normal and in the
largest text. A new part, or a new state of one, goes in the demo app, and is covered from then on. `println(rule.probe())` prints
everything on screen as text, and `rule.frames(n) { … }` reads a value on each frame of a motion.

**As a package:** an app gets the library from GitHub Packages as `com.muthukumar.northstar:northstar-design`, in the Maven
repository `https://maven.pkg.github.com/muthhukumar/northstar-design`. GitHub asks for a token with `read:packages` even though
this repo is public; without one, build it from source as an included build. To release one,
raise `design.version` in `gradle.properties`, commit, push, then push the tag `v<version>`. While the app and the design system
change together, the app can build it from here instead: Northstar does with `design.local=true` in its `local.properties`.

**Licence:** MIT, see `LICENSE`. The Geist fonts and Lucide's icons have their own: see `NOTICE`.
