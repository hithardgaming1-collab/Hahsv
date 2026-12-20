"""Timers, alarms, reminders, notes, lists, calendar."""
from gram import macro
from spec import I

macro("SHOPL", "{shopping|grocery|groceries|shopping list|market|supermarket|buy}")
macro("TODOL", "{to do|todo|task|tasks|to do list|chores|work}")
macro("MYL", "{my|the|our|a}")

I("timer", "set a timer for {dur}", slots=["dur"], train="""
{set|start|begin|create|make|put|run|launch|open|keep|use|put on|fire|kick off|initiate|activate|setup|set up} {a|an|the|my|one|another} {timer|countdown|count down} [{for|of|to|at}] <dur>
{timer|countdown|count down} {for|of|to|at} <dur>
<dur> {timer|countdown|count down}
{count down|countdown|time|time me for|time it for|alert me|notify me|let me know|ping me|buzz me|beep me|tell me|ring me|signal me|warn me|wake me|call me} {from|for|after|in|when|once|as soon as} <dur> {are over|is over|is up|has passed|have passed|have elapsed|are up|pass|elapse|go by|finish|end|done|complete|are done|is done|is complete|are complete}
{i need|i want|i would like|id like|let me|lets|i wanna|we want|we need|help me} {a|to set a|to start a|to run a|to put a|to use a|to make a|to create a} timer {for|of|to|at} <dur>
{cooking|tea|egg|pasta|rice|study|workout|nap|exercise|break|meditation|pomodoro|plank|rest|reading|coffee|noodle|oven|baking|cake|pizza|laundry|kitchen|yoga|practice|revision|focus|reading|stretch|stretching|brushing|brewing|steeping|boiling|frying|roasting} timer {for|of|to|at} <dur>
{keep|start|run|put|set} {a|the|my} {clock|counter|stopper|alarm timer|time counter|time keeper|count down timer} {for|of|to|at} <dur>
{tell me|let me know|alert me|notify me|ping me|buzz me|remind me|beep me|ring me|signal me|warn me} {when|once|as soon as|after} <dur> {have passed|are over|are up|has passed|is up|have elapsed|pass|elapse|go by|finish|end|are done}
{i have|i need|i want|i must|i should|i got to|i gotta} to {wait|rest|cook|boil|bake|steep|brew|soak|study|focus|work|exercise|meditate|nap|sleep|stretch|relax|read} for <dur>, {set|start|make} {a|the} timer
""", dev=["set a timer for 10 minutes", "start a countdown of 5 minutes", "egg timer for 7 minutes", "let me know when 20 minutes are over"],
  test=["put a timer for half an hour", "i need a timer of 1 hour", "tea timer for 3 minutes", "count down 45 seconds",
        "ping me after 15 minutes have passed", "20 minute timer"])

I("alarm", "set an alarm for {time}", slots=["time"], train="""
{set|create|make|put|add|schedule|fix|put on|start|setup|set up|new|add a new|create a new|make a new} {an|the|my|one|a} {alarm|wake up alarm|morning alarm|wakeup alarm|alarm clock|wake up call|wakeup call} [{for|at|to|on}] <atime>
{wake me|get me up|wake me up|get me out of bed|rouse me|awaken me|call me|ring me|jolt me up|ping me|shake me|nudge me|alert me|buzz me|wake us up|get me awake|have me up|wake me up early} <atime>
<atime> {alarm|wake up call|wakeup call|alarm please|wake up|alarm clock|morning alarm|alarm now}
{alarm|alarm clock|wake up alarm} {for|at|to|on} <atime>
{i need|i want|i would like|id like|let me|lets|i wanna|we want|we need|help me} {an alarm|to wake up|to get up|to be woken|to be awake|to be up|to rise|to set an alarm|an alarm clock|a wake up call|someone to wake me|you to wake me|you to wake me up} <atime>
{i have to|i need to|i must|i got to|i gotta|i should|i will have to|ill have to|i am supposed to|im supposed to} {wake up|get up|be awake|be up|rise|wake|get out of bed|leave|start} <atime>
{make sure|be sure|ensure|see to it|take care|please make sure|just make sure} {i|that i|i will|i do|i can|ill} {wake|get up|am awake|wake up|am up|rise|am out of bed} <atime>
{set|put|create|make} {a|the} {wake up|wakeup|wake-up} {call|alarm|time|reminder|ring|buzz|signal} <atime>
{dont let me|do not let me|dont allow me to|do not allow me to|dont make me|do not make me} {sleep|oversleep|sleep past|sleep beyond|miss|sleep through|snooze through|wake late|get up late|wake up late} <atime>
{ring|buzz|beep|alert|ping|signal|shout|sound} {the alarm|an alarm|the bell|a bell|the buzzer|a buzzer|the siren|a siren|loudly} <atime>
""", dev=["set an alarm for 6 am", "wake me up at 7 30", "get me up tomorrow morning", "i need to wake up at 5"],
  test=["put an alarm at 6:30 am", "alarm for tomorrow at 7", "make sure i wake up at 5 am", "dont let me oversleep tomorrow at 8",
        "create a wake up call for 6", "ring me at 4 30 am"])

I("remind", "remind me to {task}[ {time}]", slots=["task", "time"], need=["task"], train="""
{remind|tell|alert|notify|ping|prompt|nudge|buzz|signal|warn|call|message|text} me {to|about|that|of} <task> [<time>]
{remind|tell|alert|notify|ping|prompt|nudge|buzz|signal|warn} me <time> {to|about|that} <task>
{set|create|make|add|put|schedule|save|new|start|fix|register|log} {a|an|the|my} reminder {to|for|about|that|of} <task> [<time>]
{set|create|make|add|put|schedule|fix} {a|an|the|my} reminder <time> {to|for|about|that|of} <task>
{dont forget|do not forget|help me remember|let me remember|make sure i remember|i must remember|i should remember|i need to remember|i have to remember|i dont want to forget|i do not want to forget|please remember|just remember|always remind me|remind me again|dont let me forget|do not let me forget|dont allow me to forget|do not allow me to forget|never let me forget} {to|about|that|of} <task> [<time>]
{ping|buzz|alert|nudge|prompt|notify|call|message|text|signal|warn} me {about|to} <task> [<time>]
{i need|i want|i would like|id like|let me|lets|i wanna|we want|we need|help me} {a reminder|you to remind me|to be reminded|a reminder set|a note to remind me|to set a reminder} {to|for|about|that|of} <task> [<time>]
<time> {remind me|alert me|ping me|notify me|nudge me|prompt me|buzz me} {to|about|that} <task>
{can you|could you|would you|will you} {remind|tell|alert|notify|ping|nudge|prompt|buzz} me {to|about|that|of} <task> [<time>]
""", dev=["remind me to call mom at 6 pm", "set a reminder to take medicine tomorrow morning", "dont let me forget to pay the rent", "alert me about the meeting in 30 minutes"],
  test=["nudge me to drink water in 2 hours", "i need a reminder for the gym tomorrow at 6 am", "ping me about the assignment tonight at 8", "help me remember to buy milk at 5",
        "put a reminder to feed the dog at 7 pm", "tomorrow at 9 remind me to call the bank"])

I("note", "take a note {note}", slots=["note"], need=["note"], train="""
{take|make|write|create|add|save|jot|put|type|record|keep|store|start|pen|log|file} {down|up} {a|an|the|my|this|that|one} {note|memo|quick note|short note|new note|text note|voice note|reminder note|small note|brief note} [{that|saying|to self|for me|which says|of|about}] <note>
{take|make|write|create|add|save|jot|put|type|record|keep|store|start|pen|log|file} {a|an|the|my|this|that|one} {note|memo|quick note|short note|new note|text note|voice note|reminder note|small note|brief note} [{that|saying|to self|for me|which says|of|about}] <note>
{note|jot|write|put|scribble|record|log|type|save|store} {down|this|that|it|this down|that down|it down|this for me|that for me} [{that|saying|as}] <note>
{remember|keep in mind|keep a note|make a note|bear in mind|take note|note down|store this|save this|memorize|memorise|dont forget|do not forget|keep track of|take a mental note|make a mental note|log this|record this|write this} [{that|this|about|of}] <note>
{i want|let me|i need|id like|i would like|lets|i wanna|we want|help me} to {note|write|jot|save|record|store|make a note of|write down|jot down|take a note of|take note of|keep a note of|log|type|scribble|put down|pen down} <note>
{keep|save|store|add|put|file|log} {this|that|it} {in|to|into|on|under} {my|the} {notes|notebook|memo|notepad|note book|note app|notes app|memos|journal|diary} {saying|as|that}: <note>
{write|jot|put|save|store|add|scribble|log|type} <note> {in|into|on|to|under} {my|the} {notes|notebook|memo|notepad|note book|note app|notes app|memos|journal|diary}
""", dev=["take a note buy milk on the way home", "jot down the keys are in the blue drawer", "remember that locker code is 4 7 2 9", "save this in my notes parking spot b 12"],
  test=["make a note idea for a new app", "write down meeting moved to friday", "keep in mind water bill due on the 10th", "i want to note down tell mom about the trip",
        "put gym timing is 6 am in my notebook", "type this down check the tyre pressure"])

I("shop_add", "add {item} to my shopping list", slots=["item"], need=["item"], train="""
{add|put|include|append|insert|stick|throw|write|note|place|list|enter|record|save|log} <item> {to|on|in|into|onto|at the end of|under|at the bottom of} @MYL {shopping|grocery|groceries} [list]
{add|put|include|append|insert|stick|throw|write|note|place|list|enter|record|save|log} <item> {to|on|in|into|onto|at the end of} @MYL {shopping|grocery|groceries|market|buy|supermarket} list
{we are out of|we ran out of|we are running out of|we are low on|i am out of|im out of|ran out of|running low on|running out of|we dont have|we have no|i have no|there is no|theres no|there is no more|theres no more|we are short of|we are short on|i am short of|i am short on|i have run out of|we have run out of} <item> [{add it|put it|write it|note it|include it|list it|get it|buy it}] [{to|on|in} my {shopping|grocery} list]
{i need to buy|need to buy|we need to buy|i have to buy|i must buy|i should buy|i want to buy|i am going to buy|im going to buy|remind me to buy|dont forget to buy|do not forget to buy|remember to buy|buy|pick up|grab|get|fetch|bring|purchase} <item> {from the store|from the market|from the shop|from the supermarket|from the grocery store|tomorrow|today|later|on the way|on my way|this evening|this week|this weekend|soon|next time|when i go out|when i go shopping|when i go to the market|when i go to the store} {add it to my shopping list|put it on my shopping list|put it on the shopping list|add it to the shopping list|note it on my grocery list|add it to the grocery list}
{i need|we need|add|put|get} <item> on my {shopping|grocery|groceries} list
{shopping|grocery|groceries} list {add|plus|include|needs|needs more|is missing|add item|new item|should have|should include|must have|must include|also needs|also add|also include|add also|add too|add as well} <item>
{add|put} {a|an|some|more|another|one more|two more|a few|a bit of|a little|extra|lots of|plenty of} <item> {to|on|in|into} {my|the|our|a} {shopping|grocery|groceries} list
{add|put|include} <item> {to|on|in|into} {my|the|our|a} list of things to buy
""", dev=["add milk to my shopping list", "put eggs and bread on the grocery list", "we ran out of sugar add it to my shopping list", "i need to buy rice add it to the shopping list"],
  test=["write onions on my groceries list", "include washing powder in the shopping list", "we are low on coffee put it on my grocery list", "add 5 kg rice to our shopping list",
        "note toothpaste on my shopping list", "stick bananas on the grocery list"])

I("todo_add", "add {item} to my to do list", slots=["item"], need=["item"], train="""
{add|put|include|append|insert|stick|throw|write|note|place|list|enter|record|save|log} <todo> {to|on|in|into|onto|at the end of|under|at the bottom of} @MYL {to do|todo|task|tasks|to do list|chores|work} [list]
{add|put|include|append|insert|stick|throw|write|note|place|list|enter|record|save|log} <todo> {to|on|in|into|onto|at the end of} @MYL {to do|todo|task|tasks|chores|work|pending|reminder|things to do} list
{add|create|make|put|enter|log} {a|an|one|another|a new|a quick} {task|todo|to do|to do item|todo item|to do task|todo task|item|chore|job|errand} {to|for|about|called|named|saying|titled} <todo> [{to|on|in|into} {my|the|our|a} {to do|todo|task} list]
{i need to|i have to|i must|i should|i got to|i gotta|i want to|i will have to|ill have to|remind me to|dont forget to|do not forget to|remember to} <todo>, {add it|put it|write it|note it|include it|list it|save it|log it} {to|on|in|into} {my|the|our|a} {to do|todo|task} list
{i need|we need|add|put|get} <todo> on my {to do|todo|task} list
{to do|todo|task} list {add|plus|include|needs|needs more|should have|should include|must have|must include|also needs|also add|also include|add also|add too|add as well|new item} <todo>
{put|add} <todo> {on|to|in|into} my {to do|todo|task} list {for today|for tomorrow|for later|for this week|for the weekend|for the evening|for the morning|please|now|too|also|as well}
{add|put|include} <todo> {to|on|in|into} {my|the|our|a} list of things to do
""", dev=["add call the plumber to my to do list", "put pay electricity bill on my todo list", "create a task to finish report", "i need to book train tickets add it to my to do list"],
  test=["write wash the car on my task list", "include renew insurance in the to do list", "add a todo called study for exam", "put walk the dog on the chores list",
        "i must submit assignment add it to my todo list", "note down send the invoice on my tasks"])

I("shop_remove", "remove {item} from my shopping list", slots=["item"], need=["item"], train="""
{remove|delete|take|cross|strike|check|mark|tick|scratch|erase|get rid of|drop|cancel|clear|take away|wipe|rub out|knock off|cut|omit|exclude|eliminate|discard|ditch|skip|leave out|take out|pull|pick} <item> {from|off|on|out of|of|in} @MYL {shopping|grocery|groceries} [list]
{cross off|tick off|check off|strike off|mark off|scratch off|take off|cross out|strike out|knock off|rub off|wipe off|delete from|remove from|take away from|get rid of|drop from|scrap from|cut from|erase from|clear from} <item> {from|on|off|in|out of} @MYL {shopping|grocery|groceries} [list]
{i bought|i got|i have bought|i already bought|i picked up|already got|got|bought|purchased|we got|we have|i have|i already have|we already have|i already got|we already got|i just bought|i just got|we just bought|we just got|i fetched|i brought|we bought|we brought|i ordered|we ordered} <item> {so|and|now|then} {remove|cross|delete|take|tick|strike|scratch|erase|drop|clear|check|mark|cut} {it|that|this} {off|from|out of|away from} {my|the|our|a} {shopping|grocery|groceries} list
{i dont need|dont need|i do not need|no longer need|not needed|dont want|i do not want|i dont want|i no longer need|we dont need|we do not need|we no longer need|no need for|there is no need for|theres no need for|skip} <item> {{anymore|any more|now} [{from|on|in} {my|the|our|a} {shopping|grocery|groceries} list]|{on|in|from|for} {my|the|our|a} {shopping|grocery|groceries} list}
{shopping|grocery|groceries} list {remove|delete|cross|strike|tick|scratch|erase|drop|clear|check|mark|cut|take off|minus|without|exclude|omit} <item>
{done with|finished|completed|got|bought} <item> {on|from|in} my {shopping|grocery|groceries} list
""", dev=["remove milk from my shopping list", "cross off eggs from the grocery list", "i bought bread so take it off my shopping list", "i dont need sugar on my list anymore"],
  test=["delete onions from my groceries list", "tick off rice on the shopping list", "scratch coffee off my grocery list", "we already have butter remove it from the list",
        "take bananas off the shopping list", "strike tomatoes from my shopping list"])

I("todo_remove", "remove {item} from my to do list", slots=["item"], need=["item"], train="""
{remove|delete|take|cross|strike|check|mark|tick|scratch|erase|get rid of|drop|cancel|clear|take away|wipe|rub out|knock off|cut|omit|exclude|eliminate|discard|ditch|skip|leave out|take out|pull|pick} <todo> {from|off|on|out of|of|in} @MYL {to do|todo|task|tasks|chores} [list]
{cross off|tick off|check off|strike off|mark off|scratch off|take off|cross out|strike out|knock off|rub off|wipe off|delete from|remove from|take away from|get rid of|drop from|scrap from|cut from|erase from|clear from} <todo> {from|on|off|in|out of} @MYL {to do|todo|task|tasks|chores} [list]
{mark|tick|check|cross|strike|scratch|set|put|flag} <todo> {as done|as complete|as completed|as finished|done|complete|completed|finished|off} {on|from|in|off} {my|the|our|a} {to do|todo|task} list
{i finished|i completed|i did|i have finished|i have completed|i am done with|im done with|done with|finished|completed|we finished|we completed|we did|i just finished|i just completed|i just did|we just finished|we just completed|i wrapped up|i have wrapped up|i took care of|i have taken care of|i handled|i have handled|i sorted|i have sorted|i cleared|i have cleared|i checked|i have checked|i ticked|i have ticked|i crossed|i have crossed} <todo> {so|and|now|then} {remove|cross|take|delete|tick|strike|scratch|erase|drop|clear|check|mark|cut} {it|that|this} {off|from|out of|away from} {my|the|our|a} {to do|todo|task} list
{to do|todo|task} list {remove|delete|cross|strike|tick|scratch|erase|drop|clear|check|mark|cut|take off|minus|without|exclude|omit|done} <todo>
{i dont need to|dont need to|i do not need to|no longer need to|dont want to|i do not want to|i dont want to|i no longer need to|we dont need to|we do not need to|we no longer need to|no need to|there is no need to|theres no need to|cancel} <todo> {{anymore|any more|now} [{from|on|in} {my|the|our|a} {to do|todo|task} list]|{on|in|from|for} {my|the|our|a} {to do|todo|task} list}
""", dev=["remove call the plumber from my to do list", "i finished the report so cross it off my todo list", "mark wash the car as done on my task list", "delete book train tickets from the to do list"],
  test=["tick off renew insurance on the todo list", "i completed study for exam take it off my to do list", "strike pay electricity bill from my tasks", "i am done with walk the dog remove it from my list",
        "scratch send the invoice off the to do list", "check off clean the room on my todo list"])

I("shop_read", "read my shopping list", train="""
{read|show|tell|list|check|go through|read out|display|say|recite|give|open|pull up|bring up|let me hear|let me see|i want to hear|i want to see|i would like to hear|i would like to see|id like to hear|id like to see|what is on|whats on|what is in|whats in|what do i have on|what do we have on|what all is on|what all is in} [me] {my|the|our|a} {shopping|grocery|groceries} list
{what|what all|which items|which things|what items|what things|what stuff|whats|which stuff|which products|what products|which goods|what goods} {is|are|do i have|do we have|did i add|have i added|have i put|have i written|did i write|did i put|do we need|do i need|have we added|have we put|have we written|did we add|did we put|did we write|am i supposed to buy|are we supposed to buy|should i buy|should we buy|must i buy|must we buy} {on|in|inside|within|for} {my|the|our|a} {shopping|grocery|groceries} list
{what|which items|which things|what things|what stuff|which stuff} {do i|should i|must i|do we|should we|have to|need to|do i need to|do we need to|am i supposed to|are we supposed to|i have to|we have to} {need|buy|get|pick up|purchase|fetch|bring|grab} {from the market|from the store|at the store|today|from the supermarket|from the shop|from the grocery store|tomorrow|now|next|this week|when i go out|when i go shopping|when i go to the market|when i go to the store|on my way|on the way}
{do i have|is there|did i add|have i added|are there|did i put|have i put|did i write|have i written} {anything|something|any item|any items|stuff|any stuff|things|any things|some items|some stuff|some things} {on|in|inside|within} {my|the|our|a} {shopping|grocery|groceries} list
{shopping|grocery|groceries} list {please|now|check|read|contents|items|show|display|status|summary|details|info|report|update|review|overview|rundown|run through|rundown please|read out|read it|read it out|read it out loud|read it aloud}
{my|the|our} {shopping|grocery|groceries} list {please|now|check|read|contents|items|show|display|status|summary|details|info|report|update|review|overview|rundown|run through}
{whats|what is} {on|in} {the shopping|my shopping|my grocery|the grocery|our shopping|our grocery} {list|cart|basket}
""", dev=["read my shopping list", "what is on my grocery list", "what do i need to buy", "do i have anything on the shopping list"],
  test=["show me the groceries list", "tell me whats in my shopping list", "which items are on our grocery list", "go through my shopping list",
        "what should i pick up from the store", "shopping list please"])

I("todo_read", "read my to do list", train="""
{read|show|tell|list|check|go through|read out|display|say|recite|give|open|pull up|bring up|let me hear|let me see|i want to hear|i want to see|i would like to hear|i would like to see|id like to hear|id like to see|what is on|whats on|what is in|whats in|what do i have on|what do we have on|what all is on|what all is in} [me] {my|the|our|a} {to do|todo|task|tasks|chores} list
{what|which|what all} {tasks|chores|jobs|work|todos|errands|assignments|duties|pending tasks|pending work} {do i have|are pending|are left|remain|are due|are there|do i need to do|do i have to do|are on my list|are on my plate|are outstanding|are remaining|are undone|are incomplete|are not done|are yet to be done|need doing|need to be done|must be done|should be done|have to be done|are waiting|are open|are active|are scheduled|are planned|are lined up|are in my queue|are in the queue|are in the pipeline}
{what is|whats} {pending|left|remaining|due|undone|outstanding|incomplete|open|active|scheduled|planned|lined up} {on|in|for|from} {my|the|our|a} {to do|todo|task|tasks|chores} list
{what is left to do|what is pending|what is still pending|what do i still need to do|what do i still have to do|what else do i need to do|what else do i have to do|what else is left|what else is pending|what more do i need to do|what more do i have to do|what more is left|what more is pending|whats left to do|whats pending|whats still pending|what do i have to do|what do i need to do|what should i do next|what should i be doing|what am i supposed to do}
{do i have|is there|did i add|have i added|are there|did i put|have i put|did i write|have i written} {anything|something|any task|any tasks|any todo|any todos|any chores|any jobs|any errands|stuff|things|more tasks|pending tasks|pending work} {on|in|inside|within|to do on|to do in} {my|the|our|a} {to do|todo|task|tasks|chores} list
{to do|todo|task|tasks|chores} list {please|now|check|read|contents|items|show|display|status|summary|details|info|report|update|review|overview|rundown|run through}
{my|the|our} {to do|todo|task|tasks|chores} list {please|now|check|read|contents|items|show|display|status|summary|details|info|report|update|review|overview|rundown|run through}
""", dev=["read my to do list", "what tasks do i have", "what is left to do", "show me my task list"],
  test=["what is pending on my todo list", "tell me the chores on my list", "what do i still need to do", "go through my tasks",
        "do i have anything on my to do list", "to do list please"])

I("notes_read", "read my notes", train="""
{read|show|tell|play|list|go through|read out|display|open|check|recite|give|let me hear|let me see|say|pull up|bring up|i want to hear|i want to see|i would like to hear|i would like to see|id like to hear|id like to see|fetch|get|find|search|look at|look through|browse|scan|review|flip through|skim} [me] {my|the|all my|all the|every|any|saved|latest|recent|last} {notes|memos|saved notes|jottings|notebook|saved memos|jotted notes|note list|notepad|note book|note pad|memo list|memo pad|journal|diary|saved items|saved jottings}
{what|which|what all} {notes|memos|jottings} {do i have|have i saved|did i save|did i write|have i written|did i note|have i noted|did i jot|are saved|are there|have i made|did i make|did i take|have i taken|did i store|have i stored|did i keep|have i kept|did i record|have i recorded|did i log|have i logged|did i put|have i put|did i add|have i added} [{down|earlier|before|so far|today|yesterday|recently|lately}]
{do i have|are there|is there|did i save|have i saved|did i make|have i made|did i take|have i taken|did i write|have i written|did i store|have i stored|did i keep|have i kept|did i record|have i recorded|did i log|have i logged} {any|a|some|an|many|a few} {notes|memos|note|memo|jottings|saved notes|saved memos|saved items}
{what did i|what have i|what had i|what was i} {note|write|jot|save|store|ask you to remember|tell you to remember|ask you to note|ask you to save|ask you to keep|record|log|put|add|ask you to record|ask you to log|ask you to put|ask you to add|told you to remember|told you to note|told you to save|told you to keep|told you to record|told you to log|told you to put|told you to add} [{down|earlier|before|yesterday|last time|today|recently|lately|so far}]
{my|the|all my|all the} {notes|memos|notebook|memo list|note list|notepad|journal|diary} {please|now|check|read|list|show|display|status|summary|details|info|report|update|review|overview|rundown|run through}
{last|latest|recent|newest|previous|most recent|last saved|latest saved|recent saved|newest saved|previous saved} {note|memo|jotting|saved note|saved memo|saved item|entry}
{what was|whats|what is} {my|the} {last|latest|recent|newest|previous|most recent} {note|memo|jotting|saved note|saved memo|entry}
""", dev=["read my notes", "what notes do i have", "show me the latest note", "what did i ask you to remember"],
  test=["go through my memos", "do i have any saved notes", "tell me my last memo", "what did i jot down earlier",
        "let me hear all my notes", "notes please"])

I("alarms_show", "show my alarms", train="""
{show|list|open|display|see|check|view|read|tell|pull up|bring up|go to|what are|whats|what is|which are|give me|let me see|fetch|get|find|look at|look through|browse|review|flip through} [me] {my|the|all my|all the|all|current|existing|active|set|saved|upcoming|pending|scheduled} {alarms|alarm list|alarm clock|alarm settings|alarm screen|alarm page|alarm menu|alarm app|clock alarms|alarm tab|alarm section}
{what|which} {alarms|alarm} {do i have|have i set|did i set|are set|are there|are active|are on|have i got|are saved|are scheduled|are running|did i make|are pending|did i create|have i created|did i add|have i added|did i put|have i put|did i schedule|have i scheduled|are enabled|are turned on|are switched on|are ringing|are coming up|are upcoming|are due|are waiting|are open|are in the list|are in my list|are in my phone|are on my phone} [{right now|currently|already|today|tomorrow|now|so far}]
{do i have|did i set|have i set|is there|are there|have i got|did i make|have i made|did i create|have i created|did i add|have i added|did i put|have i put|did i schedule|have i scheduled|is any|are any} {an|any|some|a|many|a few} {alarm|alarms} {set|on|active|already|scheduled|running|enabled|turned on|switched on|saved|pending|upcoming|waiting|in the list|in my list}
{is|are} {my|the|an|any|that|those} {alarm|alarms} {on|set|active|enabled|scheduled|ready|running|going to ring|going to go off|turned on|switched on|saved|pending|upcoming|waiting|fine|okay|ok|correct|right}
{when|what time} {is|does|will|would|do} {my|the|next|that|my next|the next} {alarm} {go off|ring|set|scheduled|ring next|buzz|due|start|sound|beep|wake me|wake me up|fire|trigger|begin|come|come up}
{cancel|delete|remove|turn off|switch off|disable|stop|clear|edit|change|modify|manage|snooze|adjust|update|review|check|fix|reset|reschedule|postpone|delay|move} {my|the|an|all my|all the|all|that|those|any} {alarm|alarms}
{alarms|alarm list|alarm settings} {please|now|check|show|display|status|summary|details|info|report|update|review|overview|rundown}
""", dev=["show my alarms", "what alarms have i set", "is my alarm on", "when does my next alarm go off"],
  test=["list all the alarms", "do i have any alarm set", "open the alarm list", "cancel my alarm",
        "what time is my alarm", "check my alarms"])

I("timers_show", "show my timers", train="""
{show|list|open|display|see|check|view|read|tell|pull up|bring up|go to|what are|whats|what is|which are|give me|let me see|fetch|get|find|look at|look through|browse|review|flip through} [me] {my|the|all my|all the|all|current|existing|active|set|saved|upcoming|pending|scheduled|running|ongoing} {timers|timer list|countdowns|countdown list|timer screen|timer page|timer menu|timer app|clock timers|timer tab|timer section}
{what|which} {timers|timer|countdowns|countdown} {do i have|have i set|did i set|are set|are there|are active|are on|have i got|are saved|are scheduled|are running|did i make|are pending|did i create|have i created|did i add|have i added|did i put|have i put|did i start|have i started|are ongoing|are counting|are counting down|are in progress|are ticking|are going|are live|are open} [{right now|currently|already|today|now|so far}]
{do i have|did i set|have i set|is there|are there|have i got|did i make|have i made|did i create|have i created|did i add|have i added|did i put|have i put|did i start|have i started|is any|are any} {a|an|any|some|many|a few} {timer|timers|countdown|countdowns} {set|on|active|already|scheduled|running|enabled|going|ticking|ongoing|in progress|counting|counting down|live|open}
{is|are} {my|the|a|any|that|those} {timer|timers|countdown|countdowns} {on|set|active|running|going|ticking|ongoing|in progress|counting|counting down|live|open|fine|okay|ok|correct|right}
{how much|how many minutes|how many seconds|how many hours|how long|what time} {is|are|does|do|will|would} {left|remaining|on|still on|still left|still remaining|to go|still to go|left on|remaining on|left for} {the|my|that|this} {timer|countdown}
{cancel|delete|remove|stop|clear|pause|reset|edit|change|modify|manage|adjust|update|review|check|fix|reschedule|extend|cut|kill|end} {my|the|a|all my|all the|all|that|those|any} {timer|timers|countdown|countdowns}
{timers|timer list|timer settings|countdowns} {please|now|check|show|display|status|summary|details|info|report|update|review|overview|rundown}
""", dev=["show my timers", "which timers are running", "how much time is left on the timer", "cancel my timer"],
  test=["list all the timers", "do i have any countdown running", "open the timer list", "is my timer still going",
        "how long is left on my countdown", "check my timers"])

I("reminders_read", "what are my reminders", train="""
{what|which} {reminders|reminder|reminders and tasks} {do i have|have i set|did i set|are set|are there|are pending|are scheduled|are coming up|are upcoming|are due|have i got|did i ask you to set|did i ask for|am i supposed to do|have i created|did i make|did i create|did i add|do i need to do|is there|are active|are saved|are waiting|are on my list|are in my list|are on my phone|are in my phone|are left|remain|are outstanding|are open|are lined up|are in the queue|are due today|are due tomorrow|are due soon} [{today|tomorrow|now|so far|soon|right now|this week|later}]
{read|show|tell|list|check|go through|read out|display|open|see|view|give|let me hear|let me see|say|pull up|bring up|fetch|get|find|look at|look through|browse|review|flip through|i want to hear|i want to see|i would like to hear|i would like to see|id like to hear|id like to see} [me] {my|the|all my|all the|all|any|upcoming|pending|scheduled|active|saved|latest|next|coming} {reminders|reminder list|reminder|reminder screen|reminder page|reminder menu|reminder app|alerts|reminder tab|reminder section}
{do i have|did i set|have i set|is there|are there|have i got|did i make|have i made|did i create|have i created|did i add|have i added|did i put|have i put|did i schedule|have i scheduled|is any|are any|am i having|do i have any} {any|a|some|an|many|a few} {reminders|reminder|reminders set|reminders pending|reminders coming up|reminders today|reminders tomorrow|reminders soon|reminders left|reminders active|reminders saved|reminders scheduled|reminders waiting}
{what am i|what was i|what were we|what are we} {supposed|meant|going|due|expected|required|asked|told} to {do|remember|be reminded of|remember today|do today|do tomorrow|do now|do next|do soon|do later|do this week|do this evening|do tonight|do this morning|do this afternoon}
{what is|whats} {next|upcoming|due|pending|coming up|scheduled|active|saved|waiting|left|remaining|outstanding|open|lined up|first|latest} {on|in|from|for} {my|the|our} {reminders|reminder list|reminder|alerts}
{my|the|all my|all the} {reminders|reminder list|alerts} {please|now|check|read|list|show|display|status|summary|details|info|report|update|review|overview|rundown|run through}
{any|anything|something} {i need|i have|i should|i must|i am supposed|im supposed|i got|i gotta} {to remember|to do|to be reminded of|reminding|on the reminder list|on my reminders|on my reminder list} {today|later|now|tomorrow|soon|tonight|this evening|this morning|this afternoon|this week}
""", dev=["what are my reminders", "do i have any reminders", "read my reminders", "what am i supposed to do today"],
  test=["show me my upcoming reminders", "which reminders are pending", "list all the reminders", "what is next on my reminder list",
        "is there anything i need to remember", "reminders please"])

I("calendar_today", "what is on my calendar", train="""
{what|whats|which|what all} {is|are|do i have|have i got|is there|is going on|is happening|is planned|is scheduled|is lined up|is coming up|is in store|is on|are on} {on|in|for|at|with} {my|the|our} {calendar|schedule|agenda|diary|planner|day|today|timetable|plan|calendar today} [{today|now|for today|this morning|this afternoon|this evening|tonight}]
{what|which|what all} {meetings|events|appointments|plans|engagements|things|commitments|tasks|calls|classes|lectures|bookings|reservations|activities|programs|programmes|sessions|functions|parties|interviews|exams|tests|flights|trips|visits|errands} {do i have|have i got|are there|are scheduled|are on|are planned|are coming up|are lined up|are happening|are due|are set|do i have lined up|do i have planned|am i having|are booked|are in my calendar|are on my calendar|are in my schedule|are on my schedule|are in my diary|are on my diary|are in my planner|are on my planner} {today|now|this morning|this afternoon|this evening|tonight}
{read|show|tell|check|list|go through|read out|display|open|see|view|give|let me see|let me hear|say|pull up|bring up|fetch|get|find|look at|look through|browse|review|flip through|i want to hear|i want to see|i would like to hear|i would like to see|id like to hear|id like to see} [me] {my|the|all my|todays|today's|our} {calendar|schedule|agenda|planner|events|meetings|appointments|timetable|plans} [{for today|today|now}]
{do i have|am i having|have i got|is there|are there|any} {any|a|some|an|something|anything} {meetings|events|appointments|plans|meeting|event|appointment|plan|engagements|commitments|calls|classes|lectures|bookings|reservations|activities|sessions|functions|parties|interviews|exams|tests} {today|now|this morning|this afternoon|this evening|tonight|on my calendar|in my calendar|scheduled|planned|lined up|coming up|on my schedule|in my schedule|on my agenda|in my agenda|in my diary|on my diary|in my planner|on my planner}
{how|how is|hows} {my|the} {day|schedule|calendar|agenda|diary|planner|timetable|plans|today} {looking|looking like|shaping up|planned|today|looking today|going to be|going to look|going to be like|going}
{am i|are we} {free|busy|available|occupied|booked|engaged|tied up|packed|jammed|loaded|swamped|overloaded|full|committed|scheduled|taken} {today|now|this afternoon|this evening|this morning|tonight|right now|at the moment|later|later today|in the afternoon|in the evening|in the morning|at night}
{my|the|todays|today's} {agenda|schedule|calendar|plans|day|diary|planner|timetable|events|meetings|appointments} {for today|today|please|now|check|read|list|show|display|status|summary|details|info|report|update|review|overview|rundown|run through}
{what is|whats} {planned|scheduled|lined up|coming up|in store} {today|now|this morning|this afternoon|this evening|tonight|for me today|for me now|for me this morning|for me this afternoon|for me this evening|for me tonight}
""", dev=["what is on my calendar", "do i have any meetings today", "how is my day looking", "am i free this afternoon"],
  test=["read my schedule for today", "which appointments do i have this evening", "check my agenda", "whats planned for me today",
        "show me todays calendar", "am i busy tonight"])

I("calendar_tomorrow", "what is on my calendar tomorrow", train="""
{what|whats|which|what all} {is|are|do i have|have i got|is there|is going on|is happening|is planned|is scheduled|is lined up|is coming up|is in store|is on|are on} {on|in|for|at|with} {my|the|our} {calendar|schedule|agenda|diary|planner|day|timetable|plan|calendar tomorrow} tomorrow
{what|which|what all} {meetings|events|appointments|plans|engagements|things|commitments|tasks|calls|classes|lectures|bookings|reservations|activities|programs|programmes|sessions|functions|parties|interviews|exams|tests|flights|trips|visits|errands} {do i have|have i got|are there|are scheduled|are on|are planned|are coming up|are lined up|are happening|are due|are set|do i have lined up|do i have planned|am i having|are booked|are in my calendar|are on my calendar|are in my schedule|are on my schedule} tomorrow
{read|show|tell|check|list|go through|read out|display|open|see|view|give|let me see|let me hear|say|pull up|bring up|fetch|get|find|look at|look through|browse|review|flip through|i want to hear|i want to see|i would like to hear|i would like to see|id like to hear|id like to see} [me] {{my|the|all my|our} {calendar|schedule|agenda|planner|events|meetings|appointments|timetable|plans} {for tomorrow|tomorrow}|{tomorrows|tomorrow's} {calendar|schedule|agenda|planner|events|meetings|appointments|timetable|plans}}
{do i have|am i having|have i got|is there|are there|any} {any|a|some|an|something|anything} {meetings|events|appointments|plans|meeting|event|appointment|plan|engagements|commitments|calls|classes|lectures|bookings|reservations|activities|sessions|functions|parties|interviews|exams|tests} tomorrow
{how|how is|hows} {my|the} {day|schedule|calendar|agenda|diary|planner|timetable|plans} {tomorrow|looking tomorrow|shaping up tomorrow|planned for tomorrow|going to be tomorrow|going to look tomorrow|looking for tomorrow}
{am i|are we} {free|busy|available|occupied|booked|engaged|tied up|packed|jammed|loaded|swamped|overloaded|full|committed|scheduled|taken} tomorrow {morning|afternoon|evening|night|at noon|all day|during the day|in the morning|in the afternoon|in the evening|at night}
{my|the|tomorrows|tomorrow's} {agenda|schedule|calendar|plans|day|diary|planner|timetable|events|meetings|appointments} {for tomorrow|tomorrow|tomorrow please|check tomorrow|read tomorrow|list tomorrow|show tomorrow|display tomorrow|summary tomorrow|overview tomorrow}
{what is|whats} {happening|going on|planned|scheduled|lined up|coming up|in store|up} tomorrow {for me|morning|afternoon|evening|night|in the morning|in the afternoon|in the evening|at night}
""", dev=["what is on my calendar tomorrow", "do i have any meetings tomorrow", "read tomorrows schedule", "am i free tomorrow"],
  test=["which appointments do i have tomorrow", "check my agenda for tomorrow", "whats planned for me tomorrow", "how is my day looking tomorrow",
        "show me tomorrows calendar", "am i busy tomorrow evening"])

I("event_add", "add an event {event}", slots=["event"], need=["event"], train="""
{add|create|schedule|put|set up|make|book|new|fix|plan|arrange|organize|register|log|enter|insert|save|mark|block|pencil in|note|setup|start|add a new|create a new} {an|a|the|my|new|one} {event|meeting|appointment|calendar event|calendar entry|calendar item|session|booking|reservation|class|lecture|call|interview|get together|party|function} [{called|named|titled|for|about|with|on|at|to}] <event>
{add|put|mark|block|note|save|enter|insert|log|pencil in|schedule|book|fix} <event> {on|in|to|into|onto|at} {my|the|our} {calendar|schedule|diary|planner|agenda|timetable|calendar app}
{i have|ive got|i got|there is|theres|i will have|ill have|i am having|im having|we have|weve got|we got|we will have|well have|we are having|were having} {an|a} {event|meeting|appointment|class|interview|call|exam|flight|train|dinner|lunch|party|function|session|get together|visit|trip} <event>, {add it|put it|save it|note it|schedule it|book it|mark it|log it} {to|on|in|into} {my|the|our} {calendar|schedule|diary|planner|agenda}
{schedule|book|fix|plan|arrange|organize|set up|setup} <event>
{i want|i need|i would like|id like|let me|lets|i wanna|we want|we need|help me} to {add|create|schedule|put|set up|make|book|fix|plan|arrange|organize|register|log|enter|insert|save|mark|block|pencil in|note} {an|a|the|my|new|one} {event|meeting|appointment|calendar event|session|booking|class|lecture|call|interview} [{called|named|titled|for|about|with|on|at|to}] <event>
{create|make|add|new} {calendar|schedule} {event|entry|item|appointment|meeting|booking} [{called|named|titled|for|about|with|on|at|to}] <event>
""", dev=["add an event dentist appointment tomorrow at 5", "schedule a meeting with the landlord at 5 pm", "put lunch with priya tomorrow at 1 on my calendar", "i have an interview at 11 am add it to my calendar"],
  test=["book team meeting on friday at 10 am", "create a calendar event yoga class tomorrow at 7 am", "block flight to delhi tomorrow morning in my schedule", "i want to add a session called project review on monday",
        "mark birthday party on saturday on my calendar", "new appointment haircut tomorrow at 6 pm"])
