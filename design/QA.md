# Before calling a UI change done

Look at it on the release build, in light and dark, at normal text and at the largest. `./check.sh` already covers roles,
labels, 48dp targets and cut text in the demo app; this is what only eyes find. Try to break it.

## Light, glass and colour
- [ ] Light comes only off a line or the star. Glass is only on what you touch or what floats.
- [ ] Gold marks only what is on, done or next, and other colour means something too.
- [ ] A press lights exactly the shape of the thing pressed: no square corners, nothing outside its edge, never two at once.
- [ ] A field shows one edge, and it moves smoothly to focus.
- [ ] Neighbouring surfaces can be told apart in light as well as in dark. What is separate in one is separate in the other.
- [ ] Below Android 12, where glass can't blur, everything on it still reads.

## Motion
- [ ] Everything arrives and leaves smoothly. No frame where a sheet, dialog or menu just vanishes.
- [ ] Nothing swings past where it stops, and nothing loops unless something is working.
- [ ] Lists scroll plainly: no motion set off by scrolling.
- [ ] Changing a choice quickly never leaves two lit.
- [ ] A change of day or of light and dark has no flash.
- [ ] Going back lands on the same scroll position.
- [ ] With less motion on, nothing travels; light still fades.

## Layout
- [ ] Side margins and the space between sections are the same on every screen. Rows in one list share insets and height.
- [ ] Lines meet: a row's line joins the one above and below, also at the first and last row and while one opens.
- [ ] A long name wraps without touching its value, time or check.
- [ ] The notice, the add button and sheets stay clear of each other, the keyboard and the gesture bar.

## Touch and haptics
- [ ] One haptic for one change. None for a tap that changes nothing, a plain row, Back or cancel.
- [ ] Holding shows actions and never does one. Nothing swiped is beyond undoing.

## Waiting and trouble
- [ ] Each wait says what is happening. A failure stays, says why, and offers the next step.
- [ ] Loading, empty, error and full look like the same page.
