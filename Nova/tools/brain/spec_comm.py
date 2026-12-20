"""Calls, messages, apps, web, maps, weather, knowledge."""
from gram import macro
from spec import I

macro("SAYING", "{saying|that says|that|telling them|telling him|telling her|which says|with the message|and say|and tell them|and tell him|and tell her|to say|saying that|and say that|that i|with the text}")

# ----------------------------------------------------------------- phone calls
I("call_answer", "answer the call", train="""
{answer|accept|pick up|take|receive|get|attend|pickup|grab} {the|this|that|my|incoming|it} {call|phone|phone call|incoming call|ringing call|call now}
{pick up|pick it up|answer it|take it|accept it|attend it|receive it|get it|grab it|pick that up|pick this up}
{pick|attend|answer|take} {the|this|my} phone
{yes|ok|okay|sure} {answer|pick up|take|accept|attend|receive} {the call|it|that|this}
{accept|answer|pick up|attend} {please|now|it now|the call please|the call now|quickly}
{i want to|let me|i will|ill|i would like to|id like to|i need to|i wanna|lets} {answer|take|pick up|attend|receive|accept} {the|this|that} call
{receive|attend|accept|take|answer} {the|this|my|that} {call|phone call|incoming call|ringing phone}
{the phone is ringing|someone is calling|i am getting a call|im getting a call|there is a call|a call is coming|a call is coming in|i have a call|i have an incoming call|theres a call|its ringing|my phone is ringing}, {answer|pick up|take|accept|attend|get} {it|the call|that}
""", dev=["answer the call", "pick it up", "accept the incoming call", "take the call"],
  test=["attend the phone", "pick up the call please", "yes receive it", "let me answer this call",
        "my phone is ringing pick it up", "grab the call"])

I("call_end", "hang up", risk="ask", train="""
{hang up|hangup|end|cut|disconnect|terminate|drop|finish|stop|close|kill} {the|this|my|that|current|ongoing|present|running} {call|phone call|conversation|line|ongoing call|current call}
{reject|decline|cancel|refuse|dismiss|ignore|cut|silence|disconnect|deny|turn down|block|drop} {the|this|that|my|incoming|ringing} {call|phone call|incoming call}
{hang up|hang up the phone|put the phone down|hangup now|hang up now}
{i dont want to|dont want to|i do not want to|i dont wanna|i wont|i will not|i am not going to|im not going to|i refuse to} {talk|speak|answer|take|pick up|continue|chat} {to him|to her|to them|to this person|this call|that call|with him|with her|with them|any more|anymore|further}
{end|finish|terminate|close|conclude|wrap up|stop} {this|the|our|my} {conversation|discussion|phone talk}
{reject|decline|disconnect|cut|end|hang up} {it|that|this|now|please|quickly|right now|immediately}
{i am|im} {done|finished} {with|talking|speaking} {this|the|that|him|her|them} {call|conversation|chat|talk|person}
""", dev=["hang up the call", "reject the call", "cut it", "end this conversation"],
  test=["disconnect the call", "decline the incoming call", "i dont want to talk to him", "drop the call",
        "cut the line", "hang up now"])

I("speaker_on", "speakerphone on", train="""
{turn|switch|put|set} on {the|my} {speaker|speakerphone|speaker phone|loudspeaker|loud speaker|speaker mode}
{speaker|speakerphone|loudspeaker|loud speaker} {on|mode|please|now|activate|enable}
{put|switch|set|turn|move|change} {the|this|my} {call|phone|it|conversation} {on|to|onto} {speaker|speakerphone|loudspeaker|loud speaker}
{enable|activate|use|start|engage|go to|go on} {speakerphone|speaker mode|loudspeaker|the speaker|the loudspeaker|speaker phone}
{i want|let me|i need|i would like|id like|i wanna|we want|we need} {everyone|others|the others|them|all of us|everybody|my friends|my family|the room} to {hear|listen|hear this|listen to this|hear the call|listen to the call}
{use|put it on|go on|switch to|go to} {loudspeaker|speaker|speakerphone|loud speaker|speaker phone}
{make|put} {this call|the call|it|this|the phone} {on loudspeaker|on speaker|loud|public}
""", dev=["put the call on speaker", "turn on speakerphone", "i want everyone to hear this call", "loudspeaker please"],
  test=["switch to the loud speaker", "enable speaker mode", "go on speaker", "let the others hear the call",
        "speakerphone on", "set the call to speaker"])

I("speaker_off", "speakerphone off", train="""
{turn|switch|put|set|take|shut|cut} off {the|my} {speaker|speakerphone|speaker phone|loudspeaker|loud speaker|speaker mode}
{speaker|speakerphone|loudspeaker|loud speaker} {off|please off|stop|end|disable|deactivate}
{put|switch|take|move|get|set|change} {the call|it|this|the phone|this call} {off|off the|away from|back from|out of} {speaker|speakerphone|loudspeaker|loud speaker}
{disable|deactivate|stop|end|exit|leave|quit|cancel} {speakerphone|speaker mode|loudspeaker|the speaker|the loudspeaker|speaker phone}
{use|switch to|go to|back to|go back to|change to|return to} {the|my} {earpiece|ear speaker|receiver|handset|normal mode|normal speaker|private mode|ear piece|phone receiver|earphone|ear}
{make|keep|put} {this call|the call|it|this|the phone} {private|off speaker|off loudspeaker|in private|on the earpiece}
{i dont want|i do not want|no need for|i dont need|dont need} {the|any} {speaker|speakerphone|loudspeaker|loud speaker} {anymore|now|any more|on|for this}
""", dev=["turn off the speaker", "take the call off speaker", "switch to the earpiece", "disable speakerphone"],
  test=["speakerphone off", "make the call private", "stop loudspeaker", "go back to the normal receiver",
        "put the phone off speaker", "i dont need speaker anymore"])

I("call", "call {name}", risk="ask", slots=["name"], need=["name"], train="""
{give|ring} <name> a {call|ring|buzz|bell|shout|dial}
{ring|phone|call|dial|get|reach|contact|connect me to|connect me with|put me through to|ping|buzz|call up|try|call to|telephone} <name>
{i want|i need|i would like|id like|let me|lets|i wanna|we want|we need|help me} to {call|phone|ring|talk to|speak to|speak with|dial|contact|reach|call up|get in touch with|get through to|connect with} <name>
{get|call} <name> {on the phone|on the line|for me|please|now|right now|quickly|asap}
{can i|may i|let me|i need to|i want to|i would like to|id like to|i wanna|lets} {talk|speak} {to|with} <name> [on the phone]
{make|place|do|start|initiate} a {call|phone call|voice call|call out} {to|with} <name>
{call|phone|dial|ring} up <name>
{connect|put} me {through|to|with|through to|in touch with} <name>
{ring|call|dial|phone} <name> {up|back|right away|immediately|asap|again|once more|now|quickly|please}
{dial|call|ring} {the number of|the number for|the phone number of|the mobile number of|the contact|the contact named|the person named} <name>
<name> {call|ring|phone|dial} {please|now|karo}
{i have to|i must|i should|i got to|i gotta|i need to} {call|phone|ring|talk to|speak to|speak with|contact|reach|dial} <name> {now|right now|quickly|asap|urgently|immediately|today|please}
""", dev=["give mom a ring", "ring dad up", "i want to talk to priya", "can i speak with the doctor"],
  test=["get rahul on the phone", "dial up uncle raj", "i need to call my boss now", "put me through to amit",
        "make a call to sneha", "phone neha di"])

I("sms", "text {name} saying {msg}", slots=["name", "msg"], need=["name", "msg"], train="""
{send|write|shoot|drop|fire off|compose|type} {a|an} {text|message|sms|text message|msg} to <name> @SAYING <msg>
{text|message|sms|msg} <name> @SAYING <msg>
{tell|let|inform|notify|update} <name> {by text|by message|by sms|via text|via message|in a text|in a message|through a text|through a message|with a text|with a message} {that|saying} <msg>
{drop|shoot|send|fire off} <name> {a|an} {text|message|sms|line|note|msg} @SAYING <msg>
{message|text} to <name> @SAYING <msg>
{i want|id like|i would like|i need|let me|lets|i have|i wanna|we want|we need|help me} to {text|message|sms|send a message to|send a text to|msg|send an sms to|send a text message to} <name> @SAYING <msg>
{write|type|compose|draft|prepare} {a|an} {message|text|sms|msg} {for|to} <name> @SAYING <msg>
send <name> {a|an} {message|text|sms} @SAYING <msg>
{text|message|sms|msg} <name1> <msg>
{send|shoot|drop} <name1> {a text|a message|an sms|a msg} <msg>
{send|text|message} <name> {this|the following|my message|the message|a message}: <msg>
""", dev=["text mom saying i will be late", "send a message to priya that i am on my way", "let rahul know by text that dinner is ready", "drop dad a line saying call me back"],
  test=["shoot a text to neha saying happy birthday", "message uncle raj that the meeting got postponed", "write a message for sneha saying see you tomorrow",
        "text amit i reached home", "inform boss via sms that i am running late", "send an sms to didi saying thanks"])

I("whatsapp", "whatsapp {name} saying {msg}", slots=["name", "msg"], need=["name"], train="""
{send|write|shoot|drop|fire off} {a|an} {whatsapp|whats app|whatsapp message|whats app message|message on whatsapp|text on whatsapp|message on whats app|text on whats app} to <name> [@SAYING <msg>]
{whatsapp|whats app|message on whatsapp|text on whatsapp|ping on whatsapp|msg on whatsapp} <name> [@SAYING <msg>]
{open|start|go to|show|take me to|launch|bring up|pull up} {my|the|a} {whatsapp|whats app} {chat|conversation|messages|message|thread|window|chat window|chat screen} {with|of|for|to} <name>
{chat|talk|message|text|msg|speak} {with|to} <name> {on|in|using|via|through} {whatsapp|whats app}
{ping|message|text|send|msg|drop} <name> {on|in|via|through|over|using} {whatsapp|whats app} [@SAYING <msg>]
{send|drop|shoot} <name> a {whatsapp|whats app} [{message|text|msg}] [@SAYING <msg>]
{i want|let me|i need|id like|i would like|i wanna|we want|help me} to {{whatsapp|whats app|chat with} <name> [on whatsapp]|{message|text|ping} <name> on {whatsapp|whats app}} [@SAYING <msg>]
{tell|let|inform|notify} <name> {on|via|through|over|using|in} {whatsapp|whats app} {that|saying} <msg>
""", dev=["whatsapp mom saying i will be late", "open my whatsapp chat with priya", "message rahul on whatsapp", "send a whatsapp to dad that dinner is ready"],
  test=["ping neha on whats app saying see you tomorrow", "i want to chat with amit on whatsapp", "drop uncle raj a whatsapp",
        "tell sneha through whatsapp that i reached home", "go to my whats app conversation with didi", "text boss on whatsapp"])

# ----------------------------------------------------------------- apps, web, maps
I("open_app", "open {app}", slots=["app"], need=["app"], train="""
{open|launch|start|run|fire up|bring up|load|go to|switch to|take me to|show|pull up|get|boot|kick off|access} {the|my} <app> [app]
{open|launch|start|run|fire up|bring up|load|go to|switch to|take me to|show|pull up|get|access} <app> [app]
{i want|let me|i need|i would like|id like|lets|i wanna|we want|help me} to {use|open|launch|start|see|check|go to|check out|get on|get into|get to|browse|visit|enter} {the|my} <app> [app]
{start|open|launch|run} up <app>
{use|check out|visit|get on|get into|hop on|browse} [the|my] <app>
<app> {please|app|now|open|launch|on|ready|up}
{take|bring|send|get} me to <app>
{get|pull|bring|put|fire} <app> up
{use|show me|go into|get into|get on|switch over to|jump to|hop onto|hop on|move to} {the|my} <app> [app]
{check|see|look at|go through|go to} {my|the} <app> {app|inbox|feed|messages|notifications}
{i have to|i must|i should|i gotta|i need to|i want to} {use|open|check|go to} {the|my} <app> {now|quickly|real quick|first|again|once more|for a sec|for a second}
""", dev=["open whatsapp", "launch the camera app", "take me to youtube", "i want to use instagram"],
  test=["fire up spotify", "bring up my gmail", "switch to the calculator", "get google maps up",
        "jump to netflix", "i need to check zomato"])

I("search_web", "search for {query}", slots=["query"], need=["query"], train="""
{search|google|look up|find out|lookup|check|browse|research|search online|search the net|search the internet|search the web|search google|do a search|run a search|make a search} {for|about|up|on|for me|about for me|up for me|on the web for|online for|on google for} <query>
{search|google|look up|lookup|find|check} <query>
{i want|i need|i would like|let me|id like|lets|i wanna|we want|help me} to {find out|search|look up|google|check|read|browse|research|search for|look for|google for|search the web for|search online for|find} <query>
{show me|get me|find me|bring up|pull up|fetch|give me|load|display|open} {results|information|links|pages|websites|articles|videos|news|reviews|prices|deals|options|stuff|details|pages about|links about|articles about|results for|results about|info|info about|info on} {for|on|about|of|regarding} <query>
{find|get|show|fetch} me <query>
{can you|could you|would you|will you} {search|google|look up|find} <query>
{look|search|check|browse|go|surf} {on the internet|on the web|online|on google|on the net|in google|on the browser|in the browser|on chrome|in chrome} {for|about|up} <query>
{web search|internet search|google search|online search|search} {for|about|on} <query>
{open|use|launch} {the browser|google|chrome|the web} and {search|look up|find|google|check} {for|about|up} <query>
""", dev=["search for cheap flights to goa", "google how to tie a tie", "look up the latest cricket score", "i want to find out about dengue symptoms"],
  test=["find me best budget laptops", "do a search for pizza recipe", "show me results for ipl points table", "browse online for online yoga classes",
        "lookup gold rate today", "check the web for visa requirements for dubai"])

I("navigate", "navigate to {place}", slots=["place"], need=["place"], train="""
{navigate|navigation|directions|drive|route|guide me|take me|lead me|show me the way|show me the route|show directions|get directions|find the way|find directions|give me directions|give me the route|map the route|plan a route|plan the route} {to|for|towards} <place>
{how do i get|how can i get|how to go|how to get|how do i go|how can i reach|how do i reach|how to reach|how can i go|how do i drive|how can i drive|how to drive|how do i travel|how can i travel|how to travel|how long to get|how far is it} {to|at|towards} <place>
{i want|i need|i would like|id like|let me|lets|i wanna|we want|we need|help me} to {go|drive|travel|head|get|reach|ride|walk|commute|move|proceed} {to|towards} <place>
{take me|drive me|guide me|navigate me|show me the way|direct me|lead me|route me|bring me|send me|get me} {to|towards|over to|back to} <place>
{start|begin|open|turn on|launch|activate|initiate|enable} {navigation|gps|maps|directions|navigating|the navigation|the gps|the map|the maps|turn by turn|route guidance|guidance|the route|driving directions} {to|for|towards} <place>
<place> {directions|route|navigation|map|on the map|gps|please|now|way|path|driving directions|walking directions}
{set|put|change|choose|select|enter} {the|my} {destination|destination to|destination as|goal|target} {to|as|at} <place>
{what is|whats|which is|show me|tell me} the {route|way|path|best route|best way|shortest route|shortest way|fastest route|fastest way|quickest route|quickest way} {to|for|towards} <place>
{go|head|drive|ride|travel|proceed} to <place> {by car|by road|now|directly|right now|quickly|asap|today|via maps|using maps|using gps|with gps|through maps}
""", dev=["navigate to the airport", "how do i get to india gate", "take me to my college", "i want to go to the railway station"],
  test=["guide me to central mall", "give me directions to koramangala", "set the destination to phoenix mall", "which way is the stadium",
        "drive me to bandra west", "show me the fastest route to jaipur"])

I("nearby", "find {place} near me", slots=["place"], need=["place"], train="""
{find|show|search|look for|locate|get|where is|where can i find|where are|show me|search for|any|is there|find me|get me|list|give me|display|bring up|look up|help me find} {a|an|the|some|any|nearest|closest|good|best|nearby|cheap|open|top rated|famous|popular} <near> {near me|nearby|near here|around here|around me|close by|close to me|in my area|in the area|near my location|around|close to here|within walking distance|in the neighborhood|in this area|around this place|near this place|near my place}
{nearest|closest|nearby|local|neighbourhood|neighborhood} <near>
<near> {near me|nearby|around here|close by|near here|around me|close to me|in my area|nearest|closest|near my location}
{where is|where can i get|where can i find|where is there|where do i find|where could i find|where might i find|where would i find|where do i get} {the|a|an|any} {nearest|closest|nearby|good|best|local} <near>
{i need|i want|i am looking for|im looking for|i am searching for|im searching for|looking for|searching for|i would like|id like|i am trying to find|im trying to find|i have to find|i must find|we need|we want} {a|an|the|some|any} {nearby|nearest|closest|good|best|local} <near> [{near me|nearby|around here|close by|near here|around me}]
{how far is|how far} {the|a} {nearest|closest|nearby} <near>
{show|find|display|bring up|get} {all|every|many|a few|some} <near> {around|near|close to|nearby|within 5 km of|within 2 km of|in} {me|here|my location|this area|my area}
""", dev=["find a petrol pump near me", "nearest atm", "where can i find a pharmacy nearby", "i need a good restaurant around here"],
  test=["is there a hospital close by", "show me coffee shops around me", "where is the closest bank", "looking for a gym near my location",
        "get me the nearest supermarket", "any bakery nearby"])

I("weather", "what is the weather[ in {city}]", slots=["city"], train="""
{how is|hows|what is|whats|tell me|give me|show me|check|let me know|i want to know|i would like to know|read|say|display|find|look up|get me|get|update me on|brief me on} the {weather|weather outside|weather today|weather now|weather report|forecast|weather forecast|temperature|climate|weather update|weather situation|weather conditions|todays weather|current weather|current temperature|outside temperature|temperature outside} [{in|at|for|of} <city>]
{is it|will it|is it going to|is it gonna|would it|could it|might it} {rain|be sunny|be cold|be hot|be cloudy|snow|storm|be windy|be humid|be foggy|be warm|be chilly|be pleasant|be nice|be clear|get cold|get hot|pour|drizzle|thunder|shower} {today|now|later|this evening|tonight|outside|this afternoon|this morning|later today|in a while|in a bit|soon|there|here} [{in|at} <city>]
{do i|should i|will i|would i|shall i|must i|have i got to|need i} {need|carry|take|bring|wear|pack|have|get} {an umbrella|a jacket|a sweater|a raincoat|warm clothes|sunscreen|a coat|a cap|a hat|sunglasses|a scarf|woollens|light clothes|a shawl|a windcheater|gloves|boots} {today|tonight|outside|now|later|this evening|this morning|this afternoon|when i go out|when i step out|for the trip|for the journey|there|here} [{in|at} <city>]
{how hot|how cold|how warm|how cool|how humid|how windy|how chilly|how sunny|how cloudy|how rainy|how foggy} {is it|will it be|is it going to be|is it gonna be|would it be|has it been|does it get|is it getting} {outside|today|now|there|here|later|tonight|this evening|right now} [{in|at} <city>]
{weather|forecast|temperature|climate|rain|weather report|weather update} {please|now|today|update|report|check|info|status|details|here|outside}
{what is|whats|how is|hows} the {weather|temperature|climate|forecast} {like|going to be like|looking like|shaping up|at} {in|at|for|over in|over at|out in|up in|down in} <city>
<city> {weather|temperature|forecast|climate|weather today|weather report|weather update|weather now|weather right now}
{what|how} {will|is|would|does} the weather {be like|like|going to be|look like|feel like|turn out|be} {in|at|for|over in|over at|out in|up in|down in} <city>
{its|it is|looks like} {getting|going|getting very|getting really} {cold|hot|dark|cloudy|windy|stormy|humid|chilly|warm}, {whats|what is|how is} the {weather|temperature|forecast} [{in|at} <city>]
""", dev=["whats the weather like", "is it going to rain today", "do i need an umbrella", "weather in mumbai"],
  test=["how hot is it outside", "tell me the forecast for london", "should i carry a jacket tonight", "delhi temperature",
        "will it be cloudy later in pune", "give me the weather update"])

I("weather_tomorrow", "what is the weather tomorrow[ in {city}]", slots=["city"], train="""
{what|whats|how} {is|will be|will|would be|is going to be|is gonna be|might be|could be} the {weather|forecast|temperature|climate|weather report} {tomorrow|like tomorrow|going to be tomorrow|be tomorrow|looking like tomorrow|going to be like tomorrow|for tomorrow|on the next day|the next day|the day after today} [{in|at|for} <city>]
{will it|is it going to|is it gonna|would it|could it|might it} {rain|be sunny|be hot|be cold|snow|be cloudy|storm|be windy|be humid|be warm|be chilly|be pleasant|be nice|be clear|get cold|get hot|pour|drizzle|thunder} tomorrow [{in|at} <city>]
{tomorrows|tomorrow} {weather|forecast|temperature|climate|weather report|weather update|weather outlook|outlook} [{in|for|at} <city>]
{do i|should i|will i|would i|shall i|must i|need i} {need|carry|take|bring|wear|pack|have|get} {an umbrella|a jacket|a sweater|a raincoat|warm clothes|sunscreen|a coat|a cap|a hat|sunglasses|a scarf|woollens|light clothes} tomorrow [{in|at} <city>]
{weather|forecast|temperature|outlook} {for tomorrow|tomorrow|for the next day|for the day after|for the following day|the next day|for tomorrow please} [{in|at|for} <city>]
{how hot|how cold|how warm|how cool|how humid|how windy|how chilly|how sunny|how cloudy|how rainy|how foggy} {will it be|is it going to be|is it gonna be|would it be|will the day be|will tomorrow be|is tomorrow going to be} tomorrow [{in|at} <city>]
{tell me|give me|show me|check|let me know|read|say|display|find|look up|get me} {{tomorrows|tomorrow} {weather|forecast|temperature|climate|outlook}|the {weather|forecast|temperature|climate|outlook} tomorrow} [{in|at|for} <city>]
<city> {weather|temperature|forecast|climate} tomorrow
""", dev=["whats the weather tomorrow", "will it rain tomorrow", "tomorrows forecast for delhi", "do i need a jacket tomorrow"],
  test=["how cold will it be tomorrow in shimla", "weather for the next day", "is it going to be sunny tomorrow", "tomorrow temperature in goa",
        "tell me tomorrows weather", "should i carry an umbrella tomorrow"])

I("wiki", "tell me about {topic}", slots=["topic"], need=["topic"], train="""
{tell me|teach me|inform me|let me know|give me information|brief me|educate me|enlighten me|update me|fill me in} {about|on|regarding|more about|a little about|a bit about|something about|all about|everything about|some facts about|the basics of|the basics about|an overview of|a summary of|the story of|the history of} <topic>
{what do you know|do you know anything|do you know much|how much do you know|what can you tell me|what else can you tell me|what can you say|what all do you know} about <topic>
{i want|i need|i would like|id like|let me|lets|i wanna|we want|we need|help me} to {know|learn|hear|understand|read|find out|get to know|study|discover|explore|read up} {about|more about|something about|all about|everything about|a bit about|a little about|the basics of|the history of} <topic>
{give me|show me|get me|i need|fetch me|find me|bring me} {some|a bit of|a few|more|the|a little|basic|general|detailed|useful|quick|brief|short} {info|information|details|facts|background|knowledge|a summary|an overview|data|insight|notes|points|highlights|history|story|introduction|intro|description} {about|on|of|regarding|for|related to|concerning} <topic>
{explain|describe|summarize|summarise|brief me on|enlighten me about|walk me through|break down|clarify|elaborate on|go over|introduce me to|give me an intro to|teach me about} <topic> {to me|please|briefly|in simple words|in short|simply|quickly|in a few words|in one line|in two lines|in detail|properly|clearly|in simple terms|like i am five}
{history|story|facts|background|details|summary|overview|introduction|origin|origins|information|info|significance|importance|basics|highlights|description} {of|about|on|behind|regarding} <topic>
{what is the|what was the|whats the|tell me the} {story|history|background|significance|origin|importance|meaning|purpose|idea|concept|theory|science|secret|truth|mystery|legend|myth|impact|role|effect|effects|cause|causes|benefits|uses|types|kinds|features|facts} {of|behind|about|on|regarding} <topic>
""", dev=["tell me about black holes", "what do you know about albert einstein", "i want to know about the roman empire", "explain photosynthesis to me"],
  test=["give me some facts about mount everest", "brief me on machine learning", "history of the taj mahal", "i would like to learn more about volcanoes",
        "describe the solar system briefly", "tell me the story of mahatma gandhi"])
