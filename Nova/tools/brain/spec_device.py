"""Phone controls: flashlight, settings screens, sound modes, volume, brightness, device info, camera, media."""
from gram import macro
from spec import I

macro("TORCH", "{flashlight|torch|flash light|phone light|phones flashlight|led light|camera light|torch light|phone torch}")
macro("WIFI", "{wifi|wi fi|wireless|wifi network|wifi connection}")
macro("MY", "{my|the|this}")
macro("MYS", "{my|the}")
macro("SND", "{sound|volume|audio|music|media volume}")
macro("SCR", "{screen|display|phone screen|screen light}")

# ----------------------------------------------------------------- flashlight
I("torch_on", "turn on the flashlight", train="""
{turn|switch|put|fire|bring|set|get} {on|up} [the|my] @TORCH
{turn|switch|put} [the|my] @TORCH {on|up}
{enable|activate|start|use|open|launch|light up|power on} [the|my] @TORCH
@TORCH {on|please|now|up|on please}
{i need|give me|i want|get me|show me|let me have} [some|a|the] {light|@TORCH}
{light up|illuminate|brighten} [the|this] {room|place|area|dark|surroundings|path|way}
it is {dark|pitch dark|too dark|very dark|really dark} {here|in here|around here|in this room|outside|in the room|everywhere}
i {cant|can not|could not|am unable to} see {anything|a thing|in the dark|properly here|where i am going|my way|the road|the stairs|the keyhole}
{flash|shine} [a] light {for me|here|please|there|on this}
{make some|let there be|i need some|give me some|get some} light
{light up|shine|show} {something|a light|the way} {for me|please}
the {light|power|electricity|current} {went|is|has gone} {out|off|gone}
{turn on|switch on} the {light|lamp} on my phone
@TORCH {mode|function|feature} {on|please}
{use|open|turn on} {the|my} {phones|phone} @TORCH
""", dev=["switch on the torch", "i cant see anything in here", "light up the room please", "flash light on"],
  test=["fire up my phone light", "its pitch black around here", "give me some light", "could you turn the torch on",
        "enable the flashlight", "lets have the led light on"])

I("torch_off", "turn off the flashlight", train="""
{turn|switch|put|shut|cut|kill} {off|down|out} [the|my] @TORCH
{turn|switch|put|shut|cut} [the|my] @TORCH {off|down|out}
{disable|deactivate|stop|close|kill|end} [the|my] @TORCH
@TORCH {off|please off|now off|down}
{no more|enough|stop the} {light|@TORCH}
{i dont need|dont need|no need for|i do not need} [the] {light|@TORCH} {anymore|now|any more|any longer}
{put out|extinguish|darken} the {light|@TORCH}
that is enough light
{light|@TORCH} {is not needed|not needed|no longer needed} {now|anymore}
{i am done with|im done with|done with} the @TORCH
{turn off|switch off} the {light|lamp} on my phone
{stop|end} the @TORCH
""", dev=["switch off the torch", "i dont need the light anymore", "flash light off please", "kill the flashlight"],
  test=["shut off the torch", "enough light now", "put the phone light out", "disable my flashlight",
        "no more torch", "turn the led light off"])

# ----------------------------------------------------------------- settings screens
I("wifi", "open wifi settings", train="""
{open|show|go to|take me to|launch|bring up|pull up} [the|my] @WIFI {settings|options|panel|controls|menu|page|screen}
{turn|switch|put} {on|off} [the|my] @WIFI
{enable|disable|toggle|connect to|reconnect to|reconnect} [the|my] @WIFI
{connect|join|link} me to [a|the] {wifi|wi fi} {network|hotspot|router}
@WIFI {on|off|please|not working|is not working|problem|issue|settings|list}
{my|the} @WIFI {is|isnt|is not|keeps} {off|down|slow|disconnected|disconnecting|not connecting|not working|dropping}
{change|switch} [the] @WIFI {network|connection}
i {want|need} to {connect|join} to {a|the} @WIFI
{which|what} {wifi|wi fi} {networks|are available|can i connect to|is around}
{find|search for|scan for|look for} {wifi|wi fi} {networks|signals|hotspots}
{let me|help me} {connect|join} {a|the} @WIFI
""", dev=["turn on wifi", "my wifi is not working", "connect me to a wifi network", "wifi settings please"],
  test=["switch off the wi fi", "show me available wifi networks", "i need to join a wifi network",
        "toggle wireless", "take me to the wifi page", "wifi keeps disconnecting"])

I("bluetooth", "open bluetooth settings", train="""
{open|show|go to|take me to|launch|bring up|pull up} [the|my] {bluetooth|blue tooth} {settings|options|panel|controls|menu|page|screen}
{turn|switch|put} {on|off} [the|my] {bluetooth|blue tooth}
{enable|disable|toggle|activate} [the|my] {bluetooth|blue tooth}
{pair|connect|link|attach|join} [with|to] [my|the|a] {headphones|earbuds|speaker|bluetooth speaker|earphones|airpods|watch|smart watch|car|neckband|headset|bluetooth device|mouse|keyboard|bluetooth headset}
{bluetooth|blue tooth} {on|off|please|not working|is not working|problem|issue|settings|devices|list|pairing}
{my|the} {headphones|earbuds|speaker|earphones|airpods|headset} {is|are|isnt|arent|wont|will not|not} {not connecting|connecting|pairing|connected|working|not pairing|not found}
{find|search for|scan for|look for|discover} {bluetooth|blue tooth|nearby} {devices|gadgets|speakers|headphones}
{i want|i need|let me|help me} to {pair|connect} {a|my|the} {bluetooth|blue tooth|headphones|earbuds|speaker|watch}
""", dev=["turn on bluetooth", "pair my headphones", "bluetooth is not working", "connect to the bluetooth speaker"],
  test=["switch off the blue tooth", "i want to pair my earbuds", "show me bluetooth devices", "enable bluetooth please",
        "my airpods wont connect", "look for nearby bluetooth devices"])

I("mobile_data", "open mobile data settings", train="""
{turn|switch|put} {on|off} [my|the] {mobile data|cellular data|data connection|mobile internet|cellular|sim data|data|4g|5g|mobile network|data pack}
{enable|disable|toggle|activate} [my|the] {mobile data|cellular data|data connection|mobile internet|sim data|data|4g|5g|mobile network}
{open|show|go to|take me to|launch|bring up} [the|my] {mobile data|cellular data|data connection|mobile network|sim data|data usage|network} {settings|options|panel|controls|menu|page|screen}
{mobile data|cellular data|data connection|mobile internet|sim data} {on|off|please|not working|is not working|problem|issue|settings}
{my|the} {mobile data|data|mobile internet|4g|5g|cellular data} {is|isnt|is not|keeps} {off|down|slow|not working|dropping|disabled|disconnected}
{use|switch to|connect using|go online with|get online with|browse with} {mobile data|cellular data|my sim|my data|4g|5g|my sim data}
{i want|i need|let me} to {use|enable|turn on|switch on} {mobile data|cellular data|my data|internet on my sim}
{turn|switch} {on|off} the {net|internet|mobile net}
""", dev=["turn on mobile data", "switch off cellular data", "my mobile data is not working", "enable 4g"],
  test=["i want to use my sim data", "data connection settings", "switch on the mobile internet",
        "toggle the cellular", "my 5g is off", "go online with my data"])

I("airplane", "open airplane mode", train="""
{airplane|aeroplane|flight|plane} mode {on|off|settings|please|toggle|switch}
{turn|switch|put|set} {on|off} {airplane|aeroplane|flight|plane} mode
{put|set|switch|keep} [the|my] phone {in|on|to} {airplane|aeroplane|flight|plane} mode
{enable|disable|activate|deactivate|toggle} {airplane|aeroplane|flight|plane} mode
{open|show|go to|take me to|launch|bring up} {airplane|aeroplane|flight|plane} mode {settings|options|page|screen|menu}
{i am|im} {boarding|on|about to board|getting on|taking} a {flight|plane}
{i am|im} about to {fly|take off|board}
{cut|turn off|disable|stop} all {wireless|radio|network|signals|connections|connectivity}
{disconnect|disable|turn off} {every|all|everything} {wireless|network|radio|connection|connectivity}
{im|i am} {in|on} {the|a} {flight|plane|aircraft}
""", dev=["put the phone in airplane mode", "flight mode on", "i am boarding a flight", "disable airplane mode"],
  test=["switch on aeroplane mode", "set my phone to flight mode", "im about to take off", "turn off flight mode",
        "disable all wireless connections", "airplane mode settings"])

I("hotspot", "open hotspot settings", train="""
{turn|switch|put} {on|off} [the|my] {hotspot|hot spot|tethering|mobile hotspot|wifi hotspot|portable hotspot|personal hotspot}
{enable|disable|toggle|activate|start|stop|create|set up|setup} [a|the|my] {hotspot|hot spot|tethering|mobile hotspot|wifi hotspot|portable hotspot|personal hotspot}
{share|give|provide|send|offer} {my|the} {internet|data|net|connection|wifi|mobile data} {with|to} {my laptop|my friend|others|another phone|my pc|my tablet|my brother|my sister|a friend|someone|people|my colleague}
{open|show|go to|take me to|launch|bring up} [the|my] {hotspot|hot spot|tethering|mobile hotspot} {settings|options|panel|controls|menu|page|screen}
{hotspot|hot spot|tethering} {on|off|please|not working|is not working|problem|issue|settings|password|name}
{tether|connect} {my|the|a} {laptop|pc|computer|tablet|phone|friends phone|other phone} {to my phone|using my phone|with my phone|to my data|through my phone}
{i want|i need|let me|help me} to {share|use|turn on|start} {my|the} {hotspot|internet|data|net|mobile data|connection} {with|for|on} {my laptop|a friend|my pc|others|another device|my tablet}
{my laptop|my pc|my tablet|my friend|my brother} needs {internet|data|net|wifi|a connection}
""", dev=["turn on the hotspot", "share my internet with my laptop", "tethering settings", "switch off hotspot"],
  test=["start a mobile hotspot", "i want to share my data with a friend", "my laptop needs internet",
        "enable portable hotspot", "hotspot password", "tether my pc to my phone"])

I("location_settings", "open location settings", train="""
{turn|switch|put} {on|off} [the|my] {location|gps|locations|location services|gps location|location access|location sharing}
{enable|disable|toggle|activate} [the|my] {location|gps|locations|location services|gps location|location access}
{open|show|go to|take me to|launch|bring up} [the|my] {location|gps|locations|location services|gps location} {settings|options|panel|controls|menu|page|screen}
{location|gps|locations|location services} {on|off|please|not working|is not working|problem|issue|settings|accuracy}
{my|the} {gps|location|locations|location service} {is|isnt|is not|keeps|seems} {off|down|wrong|not working|inaccurate|disabled|not accurate|slow|stuck}
{allow|let|permit|enable} {apps|maps|the apps|my apps|an app|the app} {to|to use|to access} {my|the} {location|gps}
{use|share|turn on} my {location|gps} {for|with|in} {maps|apps|the app|navigation|this app}
{improve|fix|calibrate|reset} {my|the} {gps|location|location accuracy|gps accuracy}
{i want|i need|let me} to {turn on|enable|use|switch on} {my|the} {location|gps}
""", dev=["turn on location", "gps is not working", "switch off gps", "location settings"],
  test=["enable location services", "my location seems wrong", "let maps use my location", "disable gps",
        "show me the location options", "improve gps accuracy"])

I("battery_saver", "open battery saver settings", train="""
{turn|switch|put|set} {on|off} [the|my] {battery saver|power saving|power saver|power saving mode|battery saving mode|low power mode|battery saver mode|battery saving|ultra power saving|power save mode|battery optimization}
{enable|disable|toggle|activate|deactivate} [the|my] {battery saver|power saving|power saver|power saving mode|battery saving mode|low power mode|battery saver mode|battery saving|power save mode}
{save|conserve|extend|preserve|stretch|make my battery last|make the battery last} [my|the] battery
{i want|i need|let me|help me} to {save|conserve|extend|preserve|make} [my|the] battery [last longer]
{battery saver|power saving|power saver|low power mode|battery saving|power save} {on|off|please|settings|mode|options|toggle}
{open|show|go to|take me to|launch|bring up} [the|my] {battery saver|power saving|power saver|low power mode|battery saving} {settings|options|panel|controls|menu|page|screen}
{reduce|lower|cut down|limit|minimize} {battery|power} {usage|consumption|drain|use}
{make|help} {my battery|the battery|my phone} last {longer|all day|more|till night|until evening}
{stop|prevent|control|limit|restrict} {background|apps} {from|apps from} {draining|using|eating|killing} {my|the} battery
""", dev=["turn on battery saver", "save my battery", "power saving mode", "i want to extend my battery life"],
  test=["switch off low power mode", "make my battery last longer", "enable power saver", "battery saving settings",
        "reduce battery usage", "put the phone in power saving mode"])

# ----------------------------------------------------------------- sound modes
I("dnd_on", "turn on do not disturb", risk="ask", train="""
{turn|switch|put|set} {on|up} [the|my] {do not disturb|dnd|dont disturb|do not disturb mode|silent notifications|dnd mode|dont disturb mode|focus mode}
{enable|activate|start|engage|begin|go into|go to|use} [the|my] {do not disturb|dnd|dont disturb|do not disturb mode|dnd mode|focus mode|dont disturb mode}
{dont|do not} {disturb me|let anything disturb me|let anyone disturb me|disturb me now|let anyone bother me|let anything bother me|bother me}
{i dont want|no|i do not want|stop all|block all|i want no} {notifications|calls|disturbance|interruptions|distractions|alerts|buzzing|beeping|pings} {right now|for now|please|now|at the moment|for a while|for some time}
{block|mute|silence|hide|stop} {all|every|the} {notifications|alerts|calls|interruptions|pings|buzzing|distractions}
{do not disturb|dnd|dont disturb} {on|please|mode|now|activate}
{i need|i want|let me have|give me} {some|a little|a bit of|total|complete|uninterrupted} {focus|peace|silence from notifications|time without interruptions|concentration}
{leave me alone|let me concentrate|let me focus|let me work|let me study|let me sleep|let me rest|let me be}
{i am|im} {going to|about to|trying to} {sleep|study|work|focus|meditate|concentrate|rest|nap|read}, no interruptions
""", dev=["turn on do not disturb", "dont let anyone disturb me", "enable dnd", "silence all notifications"],
  test=["switch on dont disturb mode", "i want no interruptions for a while", "activate focus mode", "let me concentrate",
        "block all notifications please", "i need some peace from notifications"])

I("dnd_off", "turn off do not disturb", train="""
{turn|switch|put|set} {off|down} [the|my] {do not disturb|dnd|dont disturb|do not disturb mode|silent notifications|dnd mode|dont disturb mode|focus mode}
{disable|deactivate|stop|end|cancel|exit|quit|leave|get out of|come out of|finish} [the|my] {do not disturb|dnd|dont disturb|do not disturb mode|dnd mode|focus mode|dont disturb mode}
{allow|let|permit|enable|bring back|restore|resume} {notifications|calls|alerts|sound|pings|buzzing|messages} {again|back|through|to come|to ring|to come through|now|normally}
{do not disturb|dnd|dont disturb} {off|stop|end|disable|cancel|exit|deactivate}
{i am|im} {done|finished|free|back} {with|from|studying|working|sleeping|resting|meditating|reading} [now]
{i want|i need|let me|id like|i would like} to {receive|get|hear|see} {calls|notifications|alerts|messages|pings} {again|now|normally|as usual}
{let|allow} {people|everyone|anyone|calls|friends|family|my friends|my family} {call|reach|contact|ring|message|text|disturb} me {again|now|normally}
{wake|bring} {the phone|my phone|notifications|the notifications|alerts} {up|back|on|to life}
""", dev=["turn off do not disturb", "disable dnd", "allow notifications again", "stop dont disturb mode"],
  test=["switch off focus mode", "i am free now let calls through", "exit do not disturb", "bring back my notifications",
        "end dnd", "let people reach me again"])

I("mode_silent", "silent mode", risk="ask", train="""
{put|set|switch|turn|keep|change|move} {the|my} phone {on|to|in|into} {silent|silent mode|mute|no sound|silence|quiet mode}
{silent|silence|quiet} {mode|my phone|the phone|the ringer|ringer|ringtone|the ringtone}
{make|keep|put} {the|my} phone {silent|quiet|mute|noiseless|soundless}
{turn|switch|shut|put} {off} {the|my} {ringer|ringtone|phone sound|sound on my phone|ringing|phone ring|phone ringing}
no {ringing|ringtone|phone sound|ring} {please|now|today|for now}
{disable|stop|cut|mute} {the|my} {ringer|ringtone|phone ringing|phone ring|phone sounds|ringing}
{dont|do not} {let|make} {the|my} phone {ring|make noise|make any sound|make sound|beep|ring out|disturb}
{i am|im} {in a|at a|attending a|going to a|entering a|about to enter a|joining a} {meeting|class|theatre|temple|library|exam|interview|hospital|funeral|office}, {put|keep|make} {it|the phone|my phone} {silent|on silent|quiet|mute}
{ringer|ringtone|ring} {off|silent|mute|quiet|down to nothing}
{silent|noiseless} {please|now|phone|mode please|profile|profile on}
{set|switch|change} {the|my} {sound profile|ring profile|ringer profile|audio profile|sound mode|ring mode|ringer mode} {to|on} {silent|quiet|mute}
""", dev=["put the phone on silent", "keep my phone quiet", "silent mode please", "turn off the ringer"],
  test=["set my phone to silence", "no ringtone today", "make the phone noiseless", "im in a meeting keep it silent",
        "switch the sound profile to silent", "disable the ringing"])

I("mode_vibrate", "vibrate mode", train="""
{put|set|switch|turn|keep|change|move} {the|my} phone {on|to|in|into} {vibrate|vibration|vibrate mode|buzz mode|vibrate only|vibration mode|vibrating mode}
{vibrate|vibration} {only|mode|please|mode please|alone|instead|on}
{make|let|keep} {the|my} phone {vibrate|buzz|shake|vibrate only|buzz only} [{only|instead of ringing|rather than ringing|without ringing|but dont ring}]
{switch|change|go} {to|into} {vibrate|vibration|vibrating|buzz|vibrate only} [mode]
{dont|do not} ring, {just|only} {vibrate|buzz|shake}
{ring|ringer|ringtone|sound} {off|down}, {vibrate|vibration|buzz} {on|only|please}
{set|switch|change} {the|my} {sound profile|ring profile|ringer profile|audio profile|sound mode|ring mode|ringer mode} {to|on} {vibrate|vibration|buzz}
{let|make} {it|the phone|my phone|incoming calls|calls} {vibrate|buzz} {only|instead|rather than ring}
{use|enable|turn on|activate} {the|my} {vibration|vibrate|vibrate mode|buzzer|buzz mode}
""", dev=["put the phone on vibrate", "vibration mode", "make my phone vibrate only", "switch to vibrate"],
  test=["set the ringer profile to vibrate", "dont ring just buzz", "keep my phone buzzing instead of ringing",
        "enable vibrate mode", "vibrate only please", "let calls vibrate"])

I("mode_normal", "normal mode", train="""
{put|set|switch|turn|take|bring|move|change} {the|my} phone {on|to|in|into|out of|back to} {normal|general|ring|ringing|ringer|regular|standard|sound} mode
{normal|general|ringer|ring|ringing|regular|standard} mode {on|please|now|back|again}
{unsilence|unmute|let|make|allow} {the|my} phone {ring|make sound|make noise|ring again|ring normally|beep|ring out|sound}
{take|bring|get|put|move} {the|my} phone {off|out of} {silent|vibrate|mute|quiet|silence|dnd|do not disturb} [mode]
{stop|end|disable|cancel|exit|leave|quit|turn off} {the|my} {silent|vibrate|silence|mute|quiet} {mode|profile|setting}
{turn|switch|put} {on|up|back on} {the|my} {ringer|ringtone|ringing|phone sound|ring|phone ring|ringtone sound}
{enable|restore|resume|bring back|activate|use} {the|my} {ringer|ringtone|ringing|phone sound|normal ringing|normal sound|sound profile}
{set|switch|change} {the|my} {sound profile|ring profile|ringer profile|audio profile|sound mode|ring mode|ringer mode} {to|on|back to} {normal|general|ring|ringing|regular|default}
{i want|i need|let me|id like|i would like} {my|the} phone to {ring|make sound|ring normally|ring again|ring aloud|make noise|be loud|be normal}
""", dev=["put the phone in normal mode", "take my phone off silent", "ringer on", "general mode please"],
  test=["switch the phone to ring mode", "let my phone ring again", "get the phone out of vibrate mode",
        "restore the ringtone", "back to normal sound profile", "i want the phone to ring normally"])

# ----------------------------------------------------------------- volume
I("vol_up", "volume up", train="""
{turn|put|pump|crank|bring|raise|push|take|bump|step|move|get} {the|my} {@SND} {up|higher|louder|a notch higher|a bit higher|a little higher|a bit up|a little up}
{increase|raise|boost|bump|amplify|lift|improve|enhance|up|build up|jack up|ramp up|turn up} {the|my} {@SND}
{make|get|let} {it|the sound|the music|the volume|the audio|this|that|the video|the song|the call|the speaker} {louder|higher|stronger|more audible|clearer|louder please|a bit louder|a little louder|much louder}
{louder|volume up|more volume|more sound|a bit louder|little louder|bit louder please|louder please|up the volume|raise it|a bit more|slightly louder|much louder|even louder|louder than this}
{i cant|i can not|cant|cannot|i could not|couldnt} hear {anything|a thing|this|it|the music|the sound|properly|well|clearly|the call|the video|the song|the audio}
{its|it is|this is|the sound is|the volume is|the music is|the audio is|your voice is|the call is|the video is} {too low|too soft|too quiet|too faint|very low|very quiet|barely audible|so low|not loud enough|not audible|inaudible|really quiet|a bit low|a little low|so soft|so quiet|hardly audible}
{speak|talk|answer|reply} {louder|up|more loudly|so i can hear|loudly}
{turn it up|up the volume|pump up the volume|crank it up|raise the volume|bring the volume up|volume higher|boost it|raise the sound|make some noise|give me more sound|give me more volume|i want more sound|i need more volume}
{i want|i need|i would like|id like|give me|let me have} {more|higher|louder|extra|increased} {volume|sound|audio}
""", dev=["turn it up", "make it louder", "i cant hear the music", "the sound is too low"],
  test=["pump the volume higher", "bump up the sound a little", "this is barely audible", "increase the volume please",
        "raise the audio a bit", "its very quiet"])

I("vol_down", "volume down", train="""
{turn|put|bring|lower|push|take|step|move|get|pull|drop} {the|my} {@SND} {down|lower|quieter|softer|a notch lower|a bit lower|a little lower|a bit down|a little down}
{decrease|lower|reduce|drop|lessen|minimize|diminish|dial down|tone down|turn down|bring down|ease down|soften|dampen|trim|take down} {the|my} {@SND}
{make|get|let} {it|the sound|the music|the volume|the audio|this|that|the video|the song|the call|the speaker} {quieter|lower|softer|less loud|gentler|more quiet|a bit quieter|a little quieter|much quieter|a bit softer|a little softer}
{quieter|volume down|less volume|less sound|a bit quieter|little quieter|bit softer please|softer please|lower the volume|bring it down|a bit less|slightly quieter|much quieter|even quieter|quieter than this}
{its|it is|this is|the sound is|the volume is|the music is|the audio is|your voice is|the call is|the video is|the noise is} {too loud|too noisy|very loud|so loud|deafening|hurting my ears|too high|really loud|ear splitting|piercing|too much|a bit loud|a little loud|too strong|blasting|blaring|painfully loud}
{its|it is|this is} {hurting|killing|damaging|paining|irritating|bothering} my ears
{speak|talk|say it|answer|reply|read} {softer|quieter|lower|more quietly|more softly|quietly|softly|in a low voice}
{turn it down|down the volume|crank it down|lower the volume|bring the volume down|volume lower|reduce it|lessen the sound|lower the sound|i want less sound|i need less volume|give me less sound|give me less volume}
{i want|i need|i would like|id like|give me|let me have} {less|lower|softer|quieter|reduced} {volume|sound|audio|noise}
""", dev=["turn it down", "make it quieter", "its too loud", "the volume is too high"],
  test=["tone the sound down", "bring the music down a notch", "this is hurting my ears", "reduce the volume please",
        "lessen the audio", "its deafening in here"])

I("vol_max", "maximum volume", train="""
{set|put|turn|take|crank|push|bring|max|raise|pump|run|get|ramp} {the|my} {volume|sound|audio|music|speaker} {to|at|on|up to|all the way to} {max|maximum|full|highest|hundred percent|100 percent|100|the max|top|full blast|the limit|the maximum|the top|the highest|the full|its maximum|its max|its highest|max level|maximum level|full level}
{max|maximum|full|highest|top|loudest} {volume|sound|audio|loudness|level|blast}
{volume|sound|audio} {to|at|on} {max|full|maximum|the max|the top|highest|100|100 percent|hundred percent|full blast}
{full blast|full volume|max volume|maximum sound|highest volume|top volume|volume to the max|all the way up|as loud as possible|loudest possible|as loud as it goes|as loud as it can go|as high as possible|as high as it goes|as loud as you can|the loudest|loudest you can}
{make it|turn it up|put it|set it|crank it|push it} {as loud as possible|to the max|full blast|all the way|all the way up|to maximum|to the top|to 100|to full|as high as possible|as loud as it goes|to the limit|to the highest}
{i want|i need|give me|let me have|i would like|id like} {maximum|full|max|highest|top|the maximum|the full|the highest} {volume|sound|loudness|audio}
{i want to|let me|i need to|id like to|i would like to} {hear|listen} {it|this|everything|the music|the song|the sound} {at full volume|at max volume|at maximum volume|loudly|really loud|at the highest volume|as loud as possible|full blast|at full blast}
""", dev=["maximum volume", "full blast", "set the volume to max", "turn it up all the way"],
  test=["crank the sound to the top", "as loud as it goes", "volume at 100 percent", "max out the volume",
        "put the audio at the highest level", "give me the loudest volume"])

I("vol_min", "minimum volume", train="""
{set|put|turn|take|bring|drop|push|lower|reduce|get|pull} {the|my} {volume|sound|audio|music} {to|at|on|down to|all the way to} {min|minimum|lowest|the lowest|bottom|the minimum|the bottom|as low as possible|the min|its lowest|its minimum|its bottom|lowest level|minimum level|the very lowest|the very bottom}
{min|minimum|lowest|least|softest|quietest} {volume|sound|audio|loudness|level}
{volume|sound|audio} {to|at|on} {min|minimum|lowest|zero|the lowest|the bottom|barely audible|nothing}
{as low as possible|as quiet as possible|as soft as possible|as low as it goes|as quiet as it goes|barely audible|whisper quiet|almost silent|almost mute|nearly mute|just barely audible|the quietest|quietest possible|lowest possible|softest possible}
{make it|keep it|put it|set it|turn it|bring it|take it|drop it} {as quiet as possible|as low as possible|barely audible|whisper quiet|the lowest|to the minimum|to the lowest|to the bottom|all the way down|to minimum|to zero|as soft as possible|almost silent|nearly silent|to almost nothing}
{i want|i need|give me|let me have|i would like|id like} {minimum|lowest|least|softest|quietest|the minimum|the lowest} {volume|sound|loudness|audio}
{turn it down|bring it down|take it down|lower it|drop it} {all the way|to the minimum|to the lowest|to the bottom|to zero|as low as it goes|as far as it goes|completely|totally}
""", dev=["minimum volume", "lowest volume", "set the sound to the lowest", "make it barely audible"],
  test=["bring the volume all the way down", "as quiet as possible please", "put the audio at the minimum",
        "whisper quiet", "drop the sound to zero", "keep it nearly silent"])

I("mute", "mute", train="""
mute
mute {the|my|this|all} {@SND|video|song|playback|call|phone}
{turn|switch|put|cut|take|shut} {the|my} {sound|volume} off
no {sound|volume|audio}
{kill|shut off|disable|stop} the {sound|noise|volume}
{make|put|set} {it|this|that} {on|to} mute
{sound|volume|audio} off
zero volume
{hush|shush|silence} {now|please|everything|it all|it|the sound|the music}
{i dont want|dont want|i do not want|i dont need|i dont wanna} {any|to hear any|to hear the} {sound|volume|audio|music|noise}
{stop|end|cease} {the|all|any} {sound|noise|volume}
{no more|enough} {sound|audio|noise|volume}
""", dev=["mute the sound", "turn the volume off", "set it to mute", "i dont want any sound"],
  test=["mute everything", "cut the audio", "put this on mute", "no volume please", "silence the speaker",
        "switch the sound off"])

I("unmute", "unmute", train="""
unmute
unmute {the|my|this|all} {@SND|video|song|playback|call|phone}
{turn|switch|put|bring|get|set} {the|my} {@SND} {back on|on|back|up again|on again|back up}
{bring|get|put} {the|my} {sound|volume|audio} back
{restore|resume|reinstate|return|recover} {the|my} {sound|volume}
{take|get|bring|remove|put} {it|this|that} {off|out of|from} mute
{sound|volume|audio} {on|back|back on|restore|please on}
{i want|i need|let me|id like|i would like} {to hear|the sound|sound|my sound|my volume|volume|to listen to} {again|back|now|on|once more}
{enable|activate|switch on|turn on|bring back|restore} {the|my} {sound|volume}
{no more|stop|end|cancel|disable|exit} mute
""", dev=["unmute", "take it off mute", "bring the sound back", "turn the sound back on"],
  test=["unmute the speaker", "restore the volume", "i want to hear it again", "get the audio back",
        "switch the sound on", "cancel mute"])

# ----------------------------------------------------------------- brightness
I("bri_up", "increase brightness", train="""
{increase|raise|boost|bump|turn up|put up|bring up|crank up|up|lift|improve|enhance|jack up|ramp up|step up|push up} {the|my} {brightness|screen brightness|display brightness|screen light|backlight|light level|screen glow}
{make|get|let} {the|my} {screen|display|phone screen|phone|device} {brighter|lighter|bright|clearer|more visible|brighter please|a bit brighter|a little brighter|much brighter|more bright}
{brighter|brighten|lighten|illuminate} {the|my} {screen|display|phone screen|phone}
{the|my} {screen|display|phone screen} {is|looks|seems|appears|feels|has become|got} {too dark|very dark|too dim|dim|so dim|not bright enough|hard to see|too faint|barely visible|really dark|really dim|a bit dark|a bit dim|a little dim|a little dark|so dark|too gloomy}
{i cant|i can not|cannot|cant|i could not|couldnt|i am unable to|im unable to|i am not able to} {see|read|view|make out|look at|watch} {the|my|this} {screen|display|phone|text|words|screen properly|display properly|writing|letters|picture|video|photo|map}
{more|higher|extra|increased} {brightness|light on the screen|screen light|screen brightness|display brightness}
{light up|illuminate|brighten up|lighten up} {the|my} {screen|display}
{screen|display} {brighter|brightness up|brighter please|brightness higher|more bright|lighter}
{it is|its|it feels|it looks|everything is|everything looks} {hard|difficult|tough|impossible|not easy} to {read|see|view|make out|look at} {the screen|on my screen|the text|the display|this|anything|the words|on the phone|on the display}
{i am|im} {outside|in the sun|in sunlight|under the sun|in daylight|in bright light|in the daylight|out in the sun} and {cant|cannot|can not|am unable to|couldnt|i cant|i cannot} see {the|my} {screen|display|phone|text}
""", dev=["increase the brightness", "make the screen brighter", "the screen is too dark", "i cant see the display"],
  test=["bump up my screen light", "brighten the display please", "its hard to read the screen outside",
        "more brightness", "my phone screen looks too dim", "raise screen brightness a bit"])

I("bri_down", "decrease brightness", train="""
{decrease|lower|reduce|drop|cut|lessen|minimize|diminish|dial down|tone down|turn down|bring down|put down|dim|take down|soften|trim|step down|push down} {the|my} {brightness|screen brightness|display brightness|screen light|backlight|light level|screen glow}
{make|get|let} {the|my} {screen|display|phone screen|phone|device} {dimmer|darker|softer|less bright|dim|dark|dimmer please|a bit dimmer|a little dimmer|much dimmer|less harsh|gentler|more dim}
{dim|darken|soften|tone down} {the|my} {screen|display|phone screen|phone|brightness}
{the|my} {screen|display|phone screen} {is|looks|seems|appears|feels|has become|got} {too bright|very bright|so bright|hurting my eyes|blinding|too harsh|glaring|really bright|a bit bright|a little bright|so harsh|dazzling|too glaring|too intense|painfully bright}
{my eyes|my head|my eyes are|i am|im} {hurt|hurting|paining|aching|strained|straining|tired|burning|watering|squinting} {from|because of|due to|by|with|at} {the|my|this} {screen|display|phone|light|brightness|glare}
{less|lower|reduced|decreased|softer} {brightness|light on the screen|screen light|screen brightness|display brightness}
{screen|display} {dimmer|brightness down|dimmer please|brightness lower|less bright|darker|softer}
{its|it is|it looks|everything is|everything looks|the phone is|the phone looks} {too|very|so|really} bright {for my eyes|at night|in the dark|in bed|here|in this room|now}
{i am|im} {in bed|in the dark|at night|in a dark room|in a theatre|trying to sleep|about to sleep|going to sleep|lying down} and the {screen|display|phone} is {too bright|blinding|hurting|glaring|so bright}
""", dev=["decrease the brightness", "dim the screen", "the screen is too bright", "my eyes hurt from the screen"],
  test=["lower my screen light", "tone the display down", "its blinding in the dark", "less brightness please",
        "make my phone screen softer", "the glare is hurting my eyes"])

I("bri_max", "maximum brightness", train="""
{max|maximum|full|highest|brightest|100 percent|100|hundred percent|top} {brightness|screen brightness|screen|display|display brightness|screen light}
{set|turn|put|take|crank|push|bring|max|raise|pump|run|get|ramp} {the|my} {brightness|screen|display|screen brightness|display brightness|screen light} {to|at|on|up to|all the way to} {max|maximum|full|highest|brightest|hundred percent|100 percent|100|the max|top|the maximum|the top|the highest|the full|its maximum|its max|its highest|max level|maximum level|full level|full brightness}
{make|get|let|put} {the|my} {screen|display|phone|phone screen} {as bright as possible|brightest|as bright as it can be|fully bright|as bright as it goes|as bright as it can go|at its brightest|as bright as you can|at full brightness|the brightest|brightest possible|at maximum brightness|at max brightness|bright as it gets}
{full brightness|max brightness|maximum brightness|highest brightness|top brightness|brightness to the max|all the way bright|as bright as possible|brightest possible|brightness at 100|brightness at 100 percent|brightness at hundred percent|brightness on max|brightness on full}
{i want|i need|give me|let me have|i would like|id like} {maximum|full|max|highest|top|the maximum|the full|the highest|the top} {brightness|screen brightness|display brightness|screen light}
{i am|im} {outside|in the sun|in sunlight|under the sun|in daylight|in bright light|in the daylight|out in the sun|at the beach|on the terrace|on the roof|in the open|on the road|in the park}, {make|set|turn|put|crank|push} {it|the screen|the brightness|the display} {as bright as possible|to the max|to maximum|to full|to the highest|brightest|all the way}
""", dev=["maximum brightness", "set the brightness to full", "make the screen as bright as possible", "full brightness please"],
  test=["max out the screen brightness", "put the display at its brightest", "brightness at 100 percent",
        "crank the brightness to the top", "highest brightness", "give me the brightest screen"])

I("bri_min", "minimum brightness", train="""
{min|minimum|lowest|least|dimmest|zero} {brightness|screen brightness|screen|display|display brightness|screen light}
{set|turn|put|take|bring|drop|push|lower|reduce|get|pull|dim} {the|my} {brightness|screen|display|screen brightness|display brightness|screen light} {to|at|on|down to|all the way to} {min|minimum|lowest|zero|the lowest|bottom|the minimum|the bottom|as low as possible|the min|nothing|its lowest|its minimum|its bottom|lowest level|minimum level|the very lowest|the very bottom|the dimmest|dimmest possible}
{make|get|let|put|keep} {the|my} {screen|display|phone|phone screen} {as dim as possible|dimmest|as dark as possible|as dark as it can be|barely lit|as dim as it goes|as dim as it can go|at its dimmest|the dimmest|dimmest possible|at minimum brightness|at min brightness|as low as it goes|almost off|almost dark|nearly dark|as soft as possible|as faint as possible}
{lowest brightness|min brightness|minimum brightness|least brightness|dimmest brightness|brightness to the minimum|all the way dim|as dim as possible|dimmest possible|brightness at zero|brightness at the lowest|brightness on minimum|brightness on lowest}
{i want|i need|give me|let me have|i would like|id like} {minimum|lowest|least|dimmest|the minimum|the lowest|the dimmest} {brightness|screen brightness|display brightness|screen light}
{dim|lower|reduce|bring down|turn down|drop} {the|my} {screen|display|brightness|screen brightness} {all the way|completely|fully|to the bottom|as much as possible|as far as it goes|as low as it goes|to the lowest|to the minimum}
""", dev=["minimum brightness", "dim the screen as much as possible", "lowest brightness please", "set the brightness to the lowest"],
  test=["bring the screen brightness all the way down", "make my display as dim as it goes", "dimmest setting",
        "put the brightness at the minimum", "screen almost dark please", "least brightness"])

I("bri_auto", "automatic brightness", train="""
{auto|automatic|adaptive|smart} {brightness|screen brightness|display brightness|screen light}
{turn|switch|set|put|change} {the|my} {brightness|screen brightness|display brightness} {to|on} {auto|automatic|adaptive|smart}
{enable|turn on|switch on|activate|use|set} {auto|automatic|adaptive|smart} {brightness|screen brightness|display brightness|screen light}
{let|make|allow} {the|my} {phone|screen|display|device|system} {adjust|set|change|control|manage|handle|regulate|decide} {its|the|my} {own|brightness|screen brightness|light|display brightness} {automatically|by itself|on its own|for me|itself}
{adjust|set|change|control|manage|handle|regulate|decide} {the|my} {brightness|screen brightness|display brightness} {automatically|by itself|on its own|for me|by the phone|by the system}
{brightness|screen brightness|display brightness} {auto|automatic|adaptive|smart|on auto|on automatic|to auto|to automatic|to adaptive}
{i want|i need|id like|i would like|let me have} {the|my} {brightness|screen brightness|display brightness|screen} to {adjust|change|set itself|be automatic|be auto|be adaptive|adapt|follow the light|change by itself}
{make|keep|put|set} {the|my} {brightness|screen brightness|display brightness|screen} {automatic|auto|adaptive|smart|to adapt|adaptive again|automatic again|on auto|on automatic}
""", dev=["automatic brightness", "let the phone adjust the brightness by itself", "turn on adaptive brightness", "set the brightness to auto"],
  test=["auto brightness on", "make the screen brightness adaptive", "i want the brightness to change by itself",
        "enable smart brightness", "let the display control its own light", "switch brightness to automatic"])

# ----------------------------------------------------------------- device info
I("battery", "what is the battery level", train="""
{what is|whats|how is|hows|how much is|tell me|check|show me|give me|let me know|i want to know|i would like to know|read|say|display|find|see|look at} [the|my] {battery|charge|battery level|battery percentage|battery status|battery life|charging level|phone battery|phones battery|battery percent|charge level|charging status|power level|power left|battery health}
how much {battery|charge|juice|power|battery life|charging} {do i have|is left|is remaining|do i have left|is there|have i got|remains|is available|is on my phone|is in my phone|do i have remaining|is left on my phone|does my phone have|does the phone have}
{is my phone|is the phone|am i|is it|is my battery} {charging|fully charged|charged|plugged in|getting charged|full|at 100|low|dying|dead|almost dead|almost empty|about to die|running low|running out}
{do i|should i|must i|have i got to|will i|shall i} {need to|have to|want to} {charge|plug in|recharge} {my|the|this} phone {now|soon|today|tonight|right now|yet|already|before i leave}
{battery|charge|power} {percentage|percent|level|status|left|check|remaining|info|report|state|health|details|please|now}
how long {will|does|can|would} {my|the} {battery|phone|charge} {last|hold|go on|survive|stay on|keep going}
{is|are} {my|the} {battery|charge|power} {low|full|ok|fine|enough|critical|good|nearly empty|nearly full|about to die|dying|okay|safe|sufficient|high|healthy}
{how|how much|what} {percent|percentage} {battery|charge|power} {is left|do i have|have i got|remains|is remaining|is there|is available}
{battery|charge} {at|is at|is on|stands at|reads} what {percent|percentage|level}
""", dev=["whats the battery level", "how much charge do i have", "is my phone charging", "do i need to charge my phone"],
  test=["check my battery percentage", "how much juice is left", "tell me the battery status", "is my battery low",
        "how much power does my phone have", "how long will the charge last"])

I("ram", "how much ram is free", train="""
how much {ram|memory} {is free|do i have|is left|is available|is being used|is there|is remaining|have i got|is in use|is used|is occupied|is spare|is usable|is empty|is unused}
{check|show|tell me|what is|whats|give me|let me know|display|see|read|find|look at|i want to know|i would like to know} [my|the|phone] {ram|memory|ram usage|memory usage|ram status|free ram|free memory|available memory|ram left|memory left|ram info|memory info|ram details|memory details|ram availability}
{is|are} {my|the} {ram|memory} {full|free|ok|low|enough|fine|nearly full|almost full|running out|running low|okay|sufficient|available|used up|good|critical|high}
how much {ram|memory} {does|do} {my phone|this phone|the phone|my device|this device|my mobile|this mobile} {have|has|use|using|consume|consuming|take|taking}
{ram|memory} {check|status|usage|left|free|available|info|report|please|now}
{am i|are we} {running out of|low on|short of|out of} {ram|memory}
{is|are} {the|my} {apps|phone|phone is|device} {using|eating|consuming|taking|hogging} {too much|a lot of|all the|lots of} {ram|memory}
{free up|clear|release|check|see|show} {the|my|some} {ram|memory}
""", dev=["how much ram is free", "check my ram", "is my memory full", "how much memory does my phone have"],
  test=["tell me the ram usage", "am i running low on ram", "memory status please", "how much ram is available",
        "show the free memory", "are my apps eating all the ram"])

I("storage", "how much storage is left", train="""
how much {storage|space|disk space|free space|room|internal storage|phone storage|storage space|space on my phone|memory card space|space in my phone} {is left|do i have|is free|is available|is remaining|have i got|is there|is used|left|is on my phone|is in my phone|remains|do i have left|do i have remaining|is occupied|is usable}
{check|show|tell me|what is|whats|give me|let me know|display|see|read|find|look at|i want to know|i would like to know} [my|the|phone] {storage|free space|storage space|disk space|storage status|internal storage|space left|phone storage|storage left|storage info|storage details|storage usage|storage availability|used storage|free storage|available storage}
{is|are} {my|the} {storage|space|phone storage|internal storage|disk|disk space|memory card|sd card} {full|almost full|low|ok|enough|fine|running out|nearly full|running low|okay|sufficient|available|used up|good|critical|high|free}
{am i|are we} {running out of|low on|short of|out of|almost out of|nearly out of} {storage|space|disk space|phone storage|free space|room}
{storage|space|disk space|free space} {check|status|left|usage|free|available|info|report|please|now|remaining|details}
{do i have|have i got|is there|is there any} {enough|any|some|much|sufficient|free} {space|storage|room|disk space|free space} {left|remaining|available|on my phone|in my phone|for this|for a new app|for photos|for videos|for downloads|for apps}
how {full|empty|free} is {my|the} {phone|storage|space|disk|internal storage|phone storage}
how many {gb|gigabytes|gigs} {are free|do i have|are left|are available|are remaining|are used|are on my phone|are in my phone|is free|is left|is used|do i have left|do i have free}
""", dev=["how much storage is left", "check my free space", "is my storage full", "am i running out of space"],
  test=["tell me the storage status", "how many gb are free", "do i have enough room left", "phone storage left",
        "how full is my phone", "is there any space on my phone"])

I("online_check", "am i online", train="""
{am i|are we|is my phone|is this phone|is the phone|is my mobile|is my device} {online|connected|connected to the internet|on the internet|on wifi|on the net|on a network|on data|on mobile data|on 4g|on 5g|connected to wifi|connected to a network|offline|disconnected|connected to the net}
{do i have|is there|have i got|is there any|do we have|have we got} {internet|net|network|connection|an internet connection|data|network coverage|signal|wifi|mobile data|a connection|a network|a signal|coverage|reception|internet access|net access|online access}
{check|test|verify|see|look at|find out|confirm|inspect} {my|the} {internet|net|connection|network|internet connection|network connection|connectivity|wifi|mobile data|data connection|signal|coverage|reception|online status|internet status}
{is my|is the|is our|is this} {internet|net|connection|network|wifi|data|mobile data|signal|internet connection|network connection|connectivity|coverage|reception} {working|on|ok|fine|down|available|there|connected|active|alive|up|stable|live|running|good|okay}
{am i|are we} {getting|having|receiving|getting any|having any|receiving any} {internet|network|signal|data|wifi|reception|coverage|connection|net}
{is|has} the {internet|net|network|connection|wifi|signal|data} {gone|down|dropped|disconnected|out|off|working|failed|died|died on me|stopped|vanished|lost|disappeared}
{what|which} {kind of|type of|sort of} {connection|network|internet|net} {am i|do i have|are we|is this|is it} {on|using|connected to|having|on right now|using right now}
{am i|are we} {connected to|on|using} {wifi|mobile data|data|the wifi|my data|my wifi|a wifi|a network|the network|the internet|the net|4g|5g|cellular}
{internet|net|network|connection|connectivity|signal} {check|status|test|available|working|please|now|info|report}
""", dev=["am i online", "is my internet working", "do i have a network connection", "check my connection"],
  test=["are we connected to the net", "is the wifi down", "am i getting any signal", "which network am i on",
        "is my phone connected to the internet", "has the internet dropped"])

I("phone_model", "what phone is this", train="""
{what|which} {phone|mobile|device|handset|model|android|smartphone|cell phone|gadget} {is this|am i using|do i have|is it|is that|am i holding|is on my hand|is in my hand|have i got|do i own|are you running on|are you on|are you installed on|are we on|are we using|is this one|am i on}
{what is|whats|tell me|show me|which is|give me|let me know|display|see|read|find|look at|i want to know|i would like to know|check} {my|this|the} {phone|device|mobile|handset|smartphone|cell phone|gadget} {model|name|type|version|make|brand|details|info|specs|specifications|number|model number|model name}
{which|what} {android|os|operating system|software|system} {version|release|build|edition} {am i on|do i have|is this|is running|is installed|am i using|is it|are you on|are we on|are we using|is on my phone|is on this phone|does my phone have|does this phone have|does this phone run|does my phone run}
{what is|whats|tell me|show me|check|display|let me know} {my|this|the} {android|software|os|system} {version|release|build|edition|update|level}
{what|which} {brand|company|make|maker|manufacturer} {is|made|makes|built} {my|this|the} {phone|mobile|device|handset|smartphone}
who {made|makes|manufactured|built|produced|created|designed|developed} {my|this|the} {phone|mobile|device|handset|smartphone}
{phone|device|mobile|handset} {model|info|details|specs|name|version|type|brand} {please|now|check}
{am i|are we} {using|on|running|holding} {a|an|the} {samsung|oneplus|xiaomi|redmi|realme|oppo|vivo|pixel|iphone|nokia|motorola|narzo|poco|google|apple|android|honor|lg|sony|huawei|asus|lenovo|tecno|infinix} {phone|device|mobile|handset}
""", dev=["what phone is this", "which android version am i using", "tell me my phone model", "what device do i have"],
  test=["whats my phone name", "which android version is this", "who made this phone", "show me device details",
        "what model is my handset", "am i using a samsung"])

I("time", "what time is it", train="""
{what|whats} {is} {the|current|todays} {time|current time|time now|time right now|time at the moment|time currently|time in india|local time|time here|time there|clock time|clock|exact time|correct time|right time|actual time}
{tell me|give me|show me|say|let me know|do you know|i want to know|i would like to know|read|announce|display|find|check|see} {the|what|what is the|whats the|current} {time|current time|time now|time right now|clock|exact time|correct time|right time|actual time}
{what time|which time|what hour} {is it|is it now|is it right now|is it currently|it is now|is it at the moment|is it there|is it here|is it just now|is it exactly|is it by now|do you have|have you got|does it show|does it say|does the clock say|does the phone say|does my phone say}
{do you have|have you got|got|got any|know} the time
{time|clock} {check|please|now|status|tell|show|read|say}
{how late|what o clock|what hour} {is it|it is|is it now|is it right now}
{whats|what is} the time {now|right now|currently|please|nova|at the moment|just now|exactly|there|here|by now}
{is it|has it} {morning|evening|noon|night|late|midnight|afternoon|dinner time|lunch time|time to sleep|bedtime|time to go|time yet|time already} {yet|already|now|by now|there|here|in india}
{what does|what do} {the|my|your} {clock|watch|phone|time} {say|show|read|display|tell}
{any idea|do you know|can you tell me|could you tell me|would you tell me|please tell me|just tell me|tell me quickly|quickly tell me|quick} {what|whats} the time
""", dev=["whats the time", "tell me the time", "do you know what time it is", "how late is it"],
  test=["what hour is it now", "give me the current time", "got the time", "what does the clock say",
        "time check", "can you tell me the time please"])

I("date", "what is the date", train="""
{what|whats} {is} {the|todays|today's} {date|date today|date now|current date|date of today|date right now|date at the moment|full date|exact date|correct date|todays date|date and day|day and date}
{what day|which day|what date|which date} {is it|is today|is it today|it is|it is today|is it now|is it right now|are we on|is it currently|is it at the moment|are we at|is it here|is it there}
{tell me|give me|show me|say|let me know|do you know|i want to know|i would like to know|read|announce|display|find|check|see} {the|what|which|what is the|whats the|todays|current} {date|day|day today|current date|day of the week|todays date|day and date|date today|weekday|day of the month}
{which|what} {day of the week|day|weekday|date|month|year|day of the month|day and date|date and day} {is it|is today|are we in|are we on|is it today|it is|is it now|is this|are we}
{today's|todays} {date|day|day and date|date and day|weekday}
{what is|whats} today
{what is|whats} the {day today|day|date|day of the week|day and date|date and day} {today|now|right now|currently|at the moment|here|there}
{what year is it|which year is it|which year are we in|what year are we in|what is the year|whats the year|current year|tell me the year|what year is this|which year is this|what is the current year|whats the current year}
{date|day} {check|please|now|status|tell|show|read|say}
{what month is it|which month is it|which month are we in|what month are we in|what is the month|whats the month|current month|tell me the month}
""", dev=["what is todays date", "which day is it today", "what year is it", "tell me the date"],
  test=["whats the date today", "what day of the week is it", "which year are we in", "give me todays date",
        "what is the day today", "do you know what day it is"])

# ----------------------------------------------------------------- camera
I("photo", "take a photo", train="""
{take|click|snap|capture|shoot|grab|get|make|record|fire off|do|catch|save} {a|one|some|the|my|another|one more|a few|two} {photo|picture|pic|snap|shot|photograph|image|photos|pictures|pics|snaps|shots|photographs|images|click|snapshot}
{open|start|launch|bring up|fire up|switch on|turn on|go to|show|run|activate|get|load|access|pull up|use} {the|my|your} camera [app]
{camera|photo|picture|photo mode|picture mode|camera mode|camera app} {please|mode|now|on|open|start|ready|time}
{i want|let me|i would like|id like|i need|lets|i wanna|we want|we need|help me|can i|may i} to {take|click|snap|capture|shoot|grab|get|make|record|try|do|catch} {a|some|the|my|one|another|a few} {photo|picture|pic|photos|pictures|pics|snap|snaps|shot|shots|photograph|image|images}
{click|snap|take|capture} {this|that|the view|the scene|the moment|the sky|the sunset|the food|my food|the building|the place|the road|the street|the garden|the flowers|the document|the page|this page|a document|a page|a receipt|the receipt|the board|the whiteboard|the poster|the sign|the menu|the screen}
{let me|help me|i want to|lets|i would like to|id like to} {capture|take|click|snap|record|save|keep} {this|a|the} {moment|memory|memories|view|scene|picture|pic|photo}
{take|click|snap} {a|my|the} {pic|photo|picture|shot} {of this|of that|here|of it|of them|of him|of her|of the group|of everyone|of the family|of the kids|of my friends|of my food|of the view|of the place|of the document}
{i need|i want|let me have|get me|give me} {a|the|my} {camera|photo|picture|pic|shot|snap} {now|please|quickly|right away|asap|ready|open|up|started}
""", dev=["take a picture", "open the camera", "i want to click a photo", "snap a pic"],
  test=["capture this moment", "fire up the camera app", "shoot a photo of the view", "camera please",
        "lets take some pictures", "i need to scan a document photo"])

I("selfie", "take a selfie", train="""
{take|click|snap|capture|make|get|shoot|grab|do|record|fire off|catch} {a|one|my|another|one more|a quick|a nice|a cool|a group|a few|some} {selfie|selfies|self portrait|selfie photo|selfie pic|selfie picture}
{open|start|launch|switch to|turn on|use|go to|activate|bring up|fire up|switch on|run|show|get|load|access|pull up} {the|my} {front camera|selfie camera|selfie mode|front facing camera|front cam|selfie cam|camera for a selfie|camera in selfie mode|front lens|selfie lens|forward camera}
{selfie|selfie mode|selfie camera|front camera|selfie time|front cam|selfie cam|selfie please|selfie now|selfie on|front lens}
{let me|i want to|i would like to|lets|id like to|i wanna|we want to|we would like to|help me|can i|may i|i need to} {take|click|snap|capture|shoot|get|do|grab|record|make|try} {a|one|my|another|some|a few|a quick|a nice|a group} {selfie|selfies|self portrait}
{click|take|snap|capture|shoot|get|grab|make} {a|my|the|one} {picture|photo|pic|snap|shot|photograph|image} of {me|myself|us|ourselves|my face|my own face|me and my friends|me and my family}
{turn|flip|switch|rotate|swing|change|point} the camera {around|to me|to face me|to the front|to selfie|to my face|towards me|at me|to selfie mode|to the front camera|back to me|toward me|backwards|the other way}
{i want|i need|let me have|get me|give me} {the|my|a} {front camera|selfie camera|selfie mode|selfie|front cam|selfie cam} {now|please|quickly|right away|asap|ready|open|up|started|on}
{camera|cam} {on|in|to|for} {selfie|me|my face|myself|front|selfie mode|front mode|front camera mode}
""", dev=["take a selfie", "open the front camera", "click a picture of me", "selfie mode"],
  test=["lets take a group selfie", "switch to the selfie camera", "i want to snap a pic of myself",
        "flip the camera around to face me", "front cam please", "make a selfie"])

I("video", "record a video", train="""
{record|shoot|capture|film|take|make|do|get|grab|save} {a|the|my|one|another|a quick|a short|a long|some} {video|clip|movie|footage|recording|vlog|reel|video clip|short video|home video|video recording|screen video}
{open|start|switch to|launch|use|go to|activate|bring up|fire up|switch on|turn on|run|show|get|load|access|pull up} {the|my} {video camera|video mode|camcorder|video recorder|video recording|video recording mode|video capture|camera in video mode|camera for video|movie mode|video cam|video camera mode}
{start|begin|commence|initiate|kick off|resume} {recording|filming|shooting|capturing|a recording|a video|video recording|recording a video|filming a video|a video recording|video capture}
{video|video mode|video camera|video recording|video cam|camcorder|movie mode|recording mode|record mode} {please|now|on|mode|start|ready|time|open|begin}
{let me|i want to|i would like to|lets|id like to|i wanna|we want to|we would like to|help me|can i|may i|i need to} {record|film|shoot|capture|make|take|get|do|start|try|grab} {a|the|my|one|another|some|a quick|a short} {video|clip|movie|footage|recording|vlog|reel|video clip}
{record|film|shoot|video|tape|take a video of|make a video of} {this|that|the scene|the moment|the event|what is happening|whats happening|the show|the match|the game|the concert|the dance|the performance|the party|the celebration|the function|the view|the road|the street|the kids|the baby|my kid|my dog|my cat|the fireworks|the sunset|the ceremony|the speech|the class|the lecture|the presentation|everything|it}
{turn|switch|flip|change|set} the camera {to|into|on} {video|video mode|movie mode|recording mode|record mode|video recording|camcorder mode}
{i need|i want|let me have|get me|give me} {the|my|a} {video camera|video mode|video recorder|camcorder|video recording|video cam|movie mode} {now|please|quickly|right away|asap|ready|open|up|started|on}
""", dev=["record a video", "start recording", "open video mode", "film this"],
  test=["shoot a short clip", "switch the camera to video", "lets capture some footage", "begin filming",
        "i want to record the match", "video camera on"])

# ----------------------------------------------------------------- media
I("media_play", "play", train="""
{resume|continue|unpause|start|play|carry on|go on with|keep|proceed with|run|begin} {the|my|this|that} {music|song|track|audio|playback|video|media|player|playing|tune|playlist|podcast|movie|show|episode}
{unpause|resume|play again|resume playing|resume playback|unpause it|unpause the music|resume it|resume the song}
{keep|let it keep|dont stop|do not stop} playing
{start|begin|launch|run|fire up|get going with} {the|my} {music|songs|playlist|tunes|player|music player|audio|media|songs again|favourites|favorites|mixtape|radio|stream}
{put on|turn on|switch on|bring on|give me|let me hear|let me listen to|i want to hear|i want to listen to|id like to hear|id like to listen to|i would like to hear|i would like to listen to|play me|spin} {some|a few|a bit of|a little|my|the|any|good|nice|something|some good|some nice|some relaxing|some soothing|some random|some random good} {music|songs|tunes|audio|tracks|melodies|songs please|jams|beats|numbers|hits|stuff|something|sounds}
{press|hit|tap|click|push} play
{let|make|get} {the|my|this|that} {music|song|track|audio|player|video|tune|playlist|podcast} {play|continue|run|go on|resume|start|come back|come on|carry on|keep going|restart}
{play|start|resume|continue} {playback|the playback|playing|media|the media|player|the player|audio|the audio|where it left off|from where it stopped|from where i left|from where we left|from where it paused}
{i want|i need|let me|id like|i would like|i wanna|we want|we need|help me} {to hear|to listen to|to play|music|some music|to resume|to continue|to unpause|to start|some songs|some tunes|my music|my songs|my playlist}
""", dev=["resume the music", "put on some tunes", "continue playing", "unpause"],
  test=["start the music player", "lets hear some songs", "carry on with the song", "hit play",
        "give me some good music", "keep the music going"])

I("media_pause", "pause the music", train="""
{pause|hold|stop|freeze|halt|suspend|stop playing|stall|break|interrupt|put on hold|cease} {the|this|my|that|it|all} {music|song|track|audio|video|playback|player|media|playing|tune|playlist|podcast|movie|show|episode}
{pause|freeze it|halt it|pause it|pause that|pause this|freeze that|freeze this|stall it|stall that|pause the playback|pause everything}
{stop|quit|end|cut|cease|finish|terminate|discontinue|kill} {the|this|that|my} {music|song|track|audio|playing|playback|video|player|media|tune|playlist|podcast|movie|show|episode}
{turn off|shut off|switch off|kill|close|shut down|power off|put off|cut off} {the|this|that|my} {music|song|track|audio|player|video|tune|playlist|podcast|movie|show|episode}
{pause|stop|hold|halt|freeze} {playback|playing|the playback|the player|media|the media|everything|all media|all playback|all music|all songs|all audio}
{hold|keep|put|set} {the|this|my|that} {music|song|track|audio|video|playback|player|media|tune|playlist|podcast|movie|show|episode} {for a moment|for a sec|for a second|on hold|for a while|for some time|for now|aside|off for a bit|off for a while|off for now|paused|on pause}
{no more|enough|stop|i dont want|i do not want|i dont need|i dont wanna} {music|songs|playing|any more music|any more songs|the music|the songs}
{stop|quit|cease|end|finish} playing
{i want|i need|let me|id like|i would like|i wanna|we want|we need|help me} to {pause|stop|hold|halt|freeze|take a break from} {the|this|that|my} {music|song|track|audio|video|playback|player|media|tune|playlist|podcast|movie|show|episode|playing}
""", dev=["pause the song", "stop the music", "pause it please", "turn off the music"],
  test=["freeze the video", "halt playback", "cut the song", "put the music on hold", "no more songs",
        "pause playback for now"])

I("media_next", "next song", train="""
{next|skip|forward|change|switch|move|jump|go|advance|fast forward} {the|this|to the next|to next|to a|to another|on to the next|on to next|ahead to the next|forward to the next|to the following|to the next one|to next one|the next|a next|another|one more|some other} {song|track|music|one|tune|number|audio|video|episode|clip|item|file|title}
{skip|pass|forget|drop|ditch|bin|dump|leave|ignore|bypass|jump over|avoid|move past|get past|move on from} {this|the current|that|the present|the playing|the running|current|this current|this present|this running} {song|track|one|tune|audio|video|music|episode}
{i dont like|i hate|not|dont like|dont want|i do not like|i do not want|i dont want|i dont wanna hear|dont wanna hear|i cant stand|i dont enjoy|i dislike|i am bored of|im bored of|im tired of|i am tired of|i am sick of|im sick of|i am fed up with|im fed up with} {this|that|this one|that one|the current|this current} {song|track|music|one|tune|number|audio|video|playing|stuff|singer|artist|band|voice|sound|beat}
{another|a different|some other|a new|something different|something else|play something else|a fresh|change the|something new|a better|any other|one more|more|anything else|another one|a random} {song|track|tune|music|number|audio|video}
{next|skip|forward|advance|onward} {please|it|this one|now|song|track|one|tune|number|quickly|a song|a track|that|this|right now}
{play|put on|bring on} the next {song|track|tune|number|audio|video|episode|clip|one}
{play|put on|switch to|move to|go to|jump to|advance to|skip to|forward to|change to|bring up} {something|anything|some|another|a} {else|different|new|other|better|next|fresh|random}
{go|move|skip|jump|advance|fast forward|forward|ahead|on|onward} {to|on to|ahead to} the next {song|track|one|tune|number|audio|video|episode|clip|item|file|title}
{finish|end|stop|cut} this {song|track|one|tune|number|audio|video} {and play|and go to|and move to|and start|and put on|and begin|and then play} the next {one|song|track|tune|number|audio|video}
""", dev=["next song", "skip this track", "i dont like this song", "play something else"],
  test=["move on to the next tune", "change the song", "skip it", "jump to the following track",
        "i hate this song", "another one please"])

I("media_prev", "previous song", train="""
{previous|prior|last|earlier|former|preceding|the previous|the last|the earlier|the prior|the former|the preceding|my previous|my last|that previous|that last} {song|track|one|tune|number|audio|video|music|episode|clip|item|file|title}
{play|go to|go back to|jump to|put on|return to|switch to|move to|skip to|rewind to|take me to|bring up|bring back|get|give me|let me hear|i want|i want to hear|i want to listen to|id like to hear|id like to listen to|i would like to hear|i would like to listen to|replay|restart|repeat|redo|rerun|run|start} {the|my|that|this|a|one|an|a previous|the previous|the last|the earlier|the prior|the former|the preceding|my previous|my last|that previous|that last|that earlier|that prior} {previous|last|prior|earlier|former|preceding|song before|song from before|earlier|older|old|one before|one from before} {song|track|one|tune|number|audio|video|music|episode|clip|item|file|title|before|again|once more}
{go|take me|bring me|move|skip|jump|rewind|step|head|get me|send me} back {to the previous song|a song|one song|to the last track|to the song before|to the earlier song|to the earlier track|to the last song|to the one before|to the previous track|to the prior song|to the prior track|to the preceding song|to the preceding track|one track|a track|to the start of the previous song|to the previous one}
{replay|repeat|play again|restart|redo|rerun|run again|start again|go again|do again|put on again|bring back|get back|hear again|listen again|let me hear again|let me listen again|i want to hear again|i want to listen again|id like to hear again|id like to listen again|i would like to hear again|i would like to listen again} {the|that|this|last|previous|prior|earlier|former|preceding|the last|the previous|the prior|the earlier|the former|the preceding|that last|that previous|that prior|that earlier|that former|that preceding|this last|this previous|this prior|this earlier|this former|this preceding} {song|track|tune|one|number|audio|video|music|episode|clip|item|file|title}
{back|rewind|backward|previous|prev|before|earlier|last|go back|take back|bring back|get back} {one song|a song|a track|to the previous one|one track|song|track|one|tune|number|audio|video|music|episode|clip|item|file|title}
{i liked|i loved|i enjoyed|i want|i wanna hear|i want to hear|i miss|i missed|that was|that was a|that was a good|that was a great|that was a nice|that was an awesome|that was an amazing} {the|that|the previous|the last|the earlier|the prior|the former|the preceding|that previous|that last|that earlier|that prior|that former|that preceding|the song before|the track before|the one before} {song|track|one|tune|number|audio|video|music|episode|clip|item|file|title} {again|back|once more|one more time|before|earlier}
""", dev=["previous song", "go back to the last track", "play the previous song again", "replay that song"],
  test=["take me to the earlier track", "i want to hear the last song again", "back one song", "rewind to the prior tune",
        "go to the song before this", "play the song from before"])

I("media_play_query", "play {query}", slots=["query"], need=["query"], train="""
{play|put on|start|i want to hear|i want to listen to|let me listen to|id like to hear|lets listen to|search and play|play me|find and play|stream|i wanna hear|i wanna listen to|give me|let me hear|bring up|spin|i would like to hear|i would like to listen to|we want to hear|we want to listen to|queue up} <music>
{i feel like|i am in the mood for|im in the mood for|i am craving|im craving|i could really go for|i could do with|i fancy|how about|what about|what about some|how about some|how about playing|what about playing|i would love|id love|i love|love} {listening to|hearing|playing|some|a bit of|a little|a little bit of|listening|hearing some|playing some|to hear|to listen to|to play} <music>
{put|throw|chuck|bring|turn|switch|flip|get} on <music>
<music> {please|now|on youtube|on spotify|for me|right now|on repeat|loudly|quickly|asap|if you can|if possible|once more|please play|please put on|again}
{play|search|find|open|watch|show|put on|bring up|stream|get|look up|check} <music> {on youtube|in youtube|from youtube|using youtube|on you tube|in you tube|from you tube|on yt|in yt}
{play|put on|start|stream|spin|queue|find} {the song|the track|the video|the music|the album|the playlist|the movie|the episode|the show|the podcast|the audio|the clip|the number|the tune|the jam|the hit|the beat|the mix|the mashup|the remix|the cover|the version|a song|a track|a video|an album|a playlist|some songs|some tracks|some videos|songs|tracks|videos|music} [called|named|titled|by|from|of|like] <music>
{play|stream|put on|spin|queue|find} {songs|music|tracks|videos|hits|numbers|tunes|jams|beats|mixes|mashups|remixes|covers|versions|albums|playlists} {by|from|of|like|similar to|related to|about|for|on} <music>
{play|put on|start|stream|spin|queue|find} something {by|from|of|like|similar to|related to|about|for|on} <music>
""", dev=["play kesariya", "put on some lofi beats", "i want to hear taylor swift", "play old hindi songs on youtube"],
  test=["queue up believer", "lets listen to arijit singh", "how about some jazz", "i am in the mood for devotional songs",
        "find and play bohemian rhapsody", "throw on relaxing music"])
