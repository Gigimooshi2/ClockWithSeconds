# Top-down research cycle (started 2026-12-12)
Goal: most popular search phrases that have NO app using the exact phrase as its name. US English first.
Constraints: Play search pages and bulk Google-suggest scraping are off limits (blocked / user said stop). Use WebSearch + WebFetch on ordinary pages.
Sheet: App Ideas fd05258f-0f63-4cfb-9a8f-6bdac3eec81b node 6ce69487-3eba, revision 22 after adding "Weather Near Me" at row 2.

## Harvest so far
### Head terms, US monthly Google searches (Backlinko/Semrush, MarketingMiner)
weather 83-98M; weather tomorrow 26M; food near me 30M; restaurants near me 14-26M; translate 30M; calculator 21-25M; maps 13.7M;
english to spanish 11M; spanish to english 9M; speed test 9M; bitcoin price 8.6M; math solver 7.5M; news 16-37M
### Questions, US monthly (MarketingMiner top 100 questions)
what time is it 1.28M; where am i 846K; when is fathers day 764K; how many weeks in a year 731K; how many days until christmas 497K;
how many ounces in a gallon 472K; when is easter 400K; when is thanksgiving 384K; what time is sunset 347K; when is labor day 278K;
what time is it in hawaii 249K; where am i right now 229K; when is mothers day 225K; what time is it in california 218K;
when is the next full moon 209K; what is the weather 205K; when is memorial day 197K; how many grams in an ounce 196K;
what is the temperature 150K; how many seconds in a year 141K; what day is it today 139K; how many days in a year 138K;
how many cups in a gallon 138K; what is the weather today 133K; what county am i in 128K; when is valentines day 124K;
when is daylight savings time 121K; when is halloween 116K; when does spring start 115K; what year is it 115K; when is christmas 112K;
when does the time change 112K
### Google suggest, most popular completions by pattern (order = popularity)
calculator: age, bmi, mortgage, sip, emi, calorie, date, loan, percentage
converter: pdf to word, currency, mp3, pdf, image to pdf, pdf to excel, money, video to audio, video to mp3
timer: 5, 10, 15, 30 minute, pomodoro, 20 minute, countdown, 1 minute, 2 minute
checker: ai, grammar, plagiarism, drug interaction, ats resume
test: speed, internet speed, wifi speed, typing, network speed
counter: word, character, calorie, day, tally, step, tasbih
tracker: flight, hurricane, santa, gps
generator: random number, qr code, font, ai image, barcode, number, citation
finder: scrabble word, qibla, word, font, vessel, people, 5 letter word, stud
scanner: qr code, barcode, qr, police, obd2
near: weather near me (first completion of "weather near")
### App store generic keywords (AppTweak, US, popularity score)
vpn 86, weather 74, music 73, photo editor 72, journal 72, santa tracker 71, mail 70, maps 68, translator 68; UK: darts 75, tv remote control 71, sudoku 72, calculator 70, theory test 69

### More head terms (Ahrefs US, SEranking, SEOptimer)
weather 43-101M; weather tomorrow 20-37M; gas station(s) near me 37M; food near me 11-68M; restaurants near me 6-26M;
silver price today 7.5M; gold price today 6.5M; bitcoin price 9.5M; trending near-me: gas prices near me, air quality near me, cheapest gas near me

## Exact-name checks (WebSearch restricted to play.google.com, 2026-12-12). "exact" = app title equals the phrase (punctuation ignored)
- Weather Near Me: 0 exact found. Closest: "Weather near me: doppler radar" (com.clima.weather.doppler.radar, last update Apr 2023), "Airport weather - near me" (100+).
- Weather Tomorrow: 1 exact ("Weather Tomorrow", WEBEVIS, 50+ downloads, last update Jun 2022). Many big weather apps use the phrase in descriptions.
- Gas Station Near Me: 0 exact found; only descriptions mention it.
- Food Near Me: 2 exact (Food Near Me LLC 10+ downloads; Cliford Saint-Louis Cadet), plus "Find Food Near Me", "Thai Food Near Me".
- What Time Is It: 2 exact tiny ("What time is it ?" kids quiz 1K+; "What time is it?" Dev AppMania 10+), plus "What Time Is It? Tell Time", "What Time Is It: World Clock", "What Time Is It Right Now?" 1K+.
- Where Am I: crowded. Exact: Smartmob 1M+, Nesim Razon 10K+, mob.dev.mob 1K+, Nucciasoft 10K+, srdapp 10+, Airaghi 50+; "Where Am I - Find My Location" 100K+.
- What County Am I In: 1 exact ("What County Am I In?", What is my Elevation, 2021) + "County Names & Lines" (updated Oct 2026).
PATTERN: hugely Googled phrases mostly already have an exact-name app, but those apps are tiny (10 to 1K downloads). Google volume is not Play volume.
- 15 Minute Timer: 1 exact (Chris Kang, 1K+, last update 2017) + "Zen 15 minutes timer".
- Air Quality Near Me: 0 exact. Near: "Air Quality Near Me AQI Check" 10K+, "Air Quality Index Near Me" 50K+, "Weather & air quality near me" 100+.
- Gold Price Today: crowded ("Gold Price Today – Asaar Plus" 100K+, "– Gold Fawry" 50K+, "– Alerts", Germany...).
- What Time Is Sunset / Sunset Time Today: 0 exact; many sunrise/sunset apps.
- Day Counter: crowded (5+ exact, up to 100K+).
- Next Full Moon: 0 exact; many moon phase apps mention it.

## Written to sheet (rows 2-14, revision 23): Weather Near Me (Build), Air Quality Near Me (Build), Gas Station Near Me, Weather Tomorrow,
What Time Is Sunset, When Is the Next Full Moon (feature), What County Am I In, What Time Is It, 15 Minute Timer (feature), Food Near Me, Where Am I, Gold Price Today, Day Counter.

## Not yet checked (candidates harvested): Weather Today/Tonight, What Is the Temperature, Restaurants Near Me, Gas Prices Near Me, What Day Is It Today,
How Many Days Until Christmas, When Does the Time Change, Silver Price Today, 30/20/2 Minute Timer, Character Counter, Number Generator, Money Converter,
5 Letter Word Finder, holiday date questions (When Is Easter...), kitchen conversions (How Many Ounces in a Gallon).
## Limits: same-name counts come from web search of Play pages, not Play's own search (robots-blocked for WebFetch; Apify route denied). Confirm in user's Chrome.

# 2026-12-13: PLAY'S OWN SEARCH, via the user's Chrome (store search hl=en gl=US, top ~30 results)
Scan helper counts titles exactly equal to the phrase (EXACT) and titles starting with it (STARTS).
## Re-check of the 13 sheet rows
weather near me 26 results, exact 0, starts 0, top = AccuWeather, Windy, Weather Channel (giants)
air quality near me 29, 0/0, top = AQI, IQAir, Air Quality, AIRNow
gas station near me 30, 0/0, top = GasBuddy, Gas Station & Fuel Finder, Shell, Cheap Gas Prices Near Me, games
weather tomorrow 30, 0/0 (the 50+ download exact-name app is NOT in the top 30), giants
what time is sunset 12, 0/0, sunrise/sunset apps
when is the next full moon 30, 0/0, "Full Moon ..." apps
what county am i in 25, 0/0, results irrelevant (Where Am I apps, OfferUp, EBT); the 2021 exact-name app does not show
what time is it 30, 0/0 (tiny exact-name apps not in top 30), top = Clock, Clock
15 minute timer 30, 0/0, "MinCount - 15 Minute Timer", "The 15 Minute App"
food near me 30, 0/0, giants (Zomato, DoorDash, Uber Eats, Yelp)
where am i 17, exact 10, starts 6 -> crowded
gold price today 29, exact 0, starts 7 -> crowded
day counter 30, exact 1, starts 1 -> crowded
LESSON: a tiny exact-name app does not rank for its own phrase when giants own the topic.
## Play search-box suggestions (5 per prefix) = what people really type in Play
what: what's up, what not, what to expect, what 3 words, whatsapp (no question phrases)
weather: weather app, weather channel app, weather underground, weatherbug, weather wise
weather n: weather network, weather no ads, weather now, weathernation, weather now launcher  (NO "weather near me")
weather t: weather today, weather tracker, weather time date widget, weathertech, weather travel app
weather no: weather no ads, weather now, weather now launcher, weather norcal app, weather no ads free
weather w: weather wise, weather widget, weather widget on home screen
air qu: air quality, air quality app, air quality app free, air quality check meter, air quality index app
gas: gas buddy free app, gas price app, gas station simulator, gas n cars, gas station apps
sunset: sunset, sunset app ; sunrise: sunrise sunset app, sunrise alarm clock ; moon: moon phases
timer: timer countdown, timer app, timer alarm, timer widget, timer for kids
clock: clock app, clock widget, clock samsung, clock widgets for android ; clock w: clock widget(s) for home screen
calculator: calculator app, samsung, vault, google, plus ; counter: counter app, counter widget
temperature: temperature app, temperature sensor, temperature app for fever ; thermometer: for fever, for room temp
uv: uv light, uv light app flashlight, uv index ; pollen: pollen count app, pollen allergy tracker
tide: tides, tides near me app, tide app, tide charts ; altitude: altitude meter
countdown: countdown widget, countdown app, countdown timer, countdown to christmas ; days: days since, days to, days counter
stopwatch: stopwatch app, stopwatch timer, stopwatch widget, stopwatch free ; alarm: alarm clock for heavy sleepers
clock with: clock with seconds (#1), clock with alarm, clock with seconds on screen, clock with weather widget, clock with second hand
timer with: timer with sound, timer with alarm, timer with seconds, timer with music, timer with intervals
timer for: timer for kids, timer for chess, timer for study, timer for kids free, timer for cooking
stopwatch with: stopwatch with sound, stopwatch with notes, stopwatch with milliseconds, stopwatch with distance meter, stopwatch with alarm
calculator with: fraction, memory, history, tape, no ads ; calculator for: android, fractions, samsung, kids
alarm with: challenges, music, task, songs ; alarm for: heavy sleepers, me, kids, android phone, namaz time
flashlight with: magnifying glass, no ads, color, camera, magnifier
counter for: couples, naam jap, exercise ; reminder for: samsung, meds, drinking water, medicine, study
no ads: no ads games, no ads browser, no ads music player
## Scans of Play-suggested phrases (results / exact / starts / what is on top)
weather no ads 9 / 0 / 0 generic weather apps
weather now 14 / 0 / 3 taken ; weather today 30 / 0 / 0 giants ; pollen count 29 / 0 / 3 ; uv index 13 / 1 / 4
timer for kids 29 / 0 / 1 ; counter widget 30 / 1 / 0 ; countdown widget 30 / 1 / 4 ; days since 29 / 1 / 6
weather time date widget 28 / 0 / 0 (clock+weather widgets) ; air quality index 29 / 1 / 3 ; sunrise sunset 30 / 1 / 4
timer alarm 30 / 0 / 0 generic clocks ; temperature sensor 30 / 0 / 0 thermometer apps (phones lack the sensor: skip)
clock with alarm 30 / 0 / 0 generic clocks
clock with second hand 14 / 0 / 0 generic clocks   <-- fits Analog Clock with Seconds code
timer with sound 30 / 0 / 0 generic ; timer with alarm 30 / 0 / 0 generic ; timer with music 30 / 0 / 0 sleep/music timers
timer with intervals 30 / 0 / 0 but Interval Timer apps dominate ; timer for study 30 / 0 / 0 study timers dominate ; timer for cooking 30 / 0 / 0 kitchen timers dominate
stopwatch with sound 11 / 0 / 0 generic   <-- thin
stopwatch with alarm 10 / 0 / 0 generic   <-- thin
stopwatch with notes 30 / 0 / 2 taken
calculator with memory 29 / 1 / 0 : the exact-name app (rated 2.0) ranks #2 = proof exact names rank on long-tail phrases
calculator with tape 30 / 0 / 0 but tape calculators dominate ; calculator with no ads 29 / 0 / 0 generic ; calculator for kids 29 / 1 / 1
flashlight with no ads 30 / 0 / 0 generic ; flashlight with color 9 / 0 / 0 thin
alarm for kids 30 / 0 / 0 kids alarm apps ; reminder for meds 8 / 0 / 0 but Medisafe etc.

## Dec 13 (later) - Play Console search-terms read, email, sheet
- Grow overview (28 days) has no "Google Play search" traffic source and no search-term breakdown, on any of 6 apps checked.
  Sources listed: "Google Play explore", "Paid and direct", "Unattributed" only.
  - Clock with Seconds: exposures 192 (explore 185, paid/direct 7); acquisitions 324 (unattributed 308, explore 11, paid/direct 5); first opens 37; MAD 944. Store listing: 53 visitors, 12 install clicks, 23%.
  - Stopwatch with Milliseconds: exposures 333 (explore 331, paid/direct 2); acquisitions 7; first opens 3.
  - Speaker Test Left Right: exposures 552 (explore 550, paid/direct 2); acquisitions 28; first opens 7.
  - Big Button Calculator: exposures 114; acquisitions 7; first opens 2.
  - Days Between Dates: exposures 69; acquisitions 4 (all explore); first opens 2.
  - World Clock with Seconds: exposures 146 (all explore). Headphone Alarm: exposures 57 (all explore).
- Where Play does keep search-term data: Store listings > Create custom store listing > step 2 > audience "search keyword".
  The picker has a table (keyword group / listing visitors / % of visitors / conversion). For Clock with Seconds it says
  "no historical search data"; typing "clock" or "clock with seconds" returns the group with "no data" in every column.
  So custom listings by keyword ARE offered (up to 500 keywords), but the apps are too small for Play to show numbers yet.
  Country filter in that picker ("shows popular keywords in the region") not tested - button did not open via script.
  Closed without saving; nothing created.
- Email (gigimooshi2, Chrome): no rejection / policy / AdMob mail since Dec 2. IARC rating notices Dec 9 for the new apps.
  Play Developer Program update Dec 9: memory-use and DEX rules, deadline Feb 15 2027 (DEX rule only for apps >10 MB of DEX).
  Other: sharon13549@gmail.com (recovery = gigimooshi2) to be deleted Jun 10 2027 for inactivity; new iPhone sign-in on
  gomba.chekroun@gmail.com Dec 10; cold pitch from ryan@ontoprank.app (ignore).
- Sheet rev 24: column J filled for rows 2-14 with Play-search counts; 11 Play-suggested candidates added as rows 15-25.
  Verdicts in rows 2-14 NOT changed (waiting for user's yes).
- Cleanup: suitP/suitG/suitH/suitM removed from localStorage, tab closed.
