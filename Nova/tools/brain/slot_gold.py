"""Hand annotated slot values for the dev / test phrases of the intents that carry slots.
Format:  phrase ||| slot=value ; slot=value      (a phrase with nothing after ||| has no slot value)
Phrases of slot-bearing intents that are not listed are simply not scored for slots."""
RAW = """
give mom a ring ||| name=mom
ring dad up ||| name=dad
i want to talk to priya ||| name=priya
can i speak with the doctor ||| name=the doctor
get rahul on the phone ||| name=rahul
dial up uncle raj ||| name=uncle raj
i need to call my boss now ||| name=my boss
put me through to amit ||| name=amit
make a call to sneha ||| name=sneha
phone neha di ||| name=neha di
text mom saying i will be late ||| name=mom ; msg=i will be late
send a message to priya that i am on my way ||| name=priya ; msg=i am on my way
let rahul know by text that dinner is ready ||| name=rahul ; msg=dinner is ready
drop dad a line saying call me back ||| name=dad ; msg=call me back
shoot a text to neha saying happy birthday ||| name=neha ; msg=happy birthday
message uncle raj that the meeting got postponed ||| name=uncle raj ; msg=the meeting got postponed
write a message for sneha saying see you tomorrow ||| name=sneha ; msg=see you tomorrow
text amit i reached home ||| name=amit ; msg=i reached home
inform boss via sms that i am running late ||| name=boss ; msg=i am running late
send an sms to didi saying thanks ||| name=didi ; msg=thanks
whatsapp mom saying i will be late ||| name=mom ; msg=i will be late
open my whatsapp chat with priya ||| name=priya
message rahul on whatsapp ||| name=rahul
send a whatsapp to dad that dinner is ready ||| name=dad ; msg=dinner is ready
ping neha on whats app saying see you tomorrow ||| name=neha ; msg=see you tomorrow
i want to chat with amit on whatsapp ||| name=amit
drop uncle raj a whatsapp ||| name=uncle raj
tell sneha through whatsapp that i reached home ||| name=sneha ; msg=i reached home
go to my whats app conversation with didi ||| name=didi
text boss on whatsapp ||| name=boss
open whatsapp ||| app=whatsapp
launch the camera app ||| app=camera
take me to youtube ||| app=youtube
i want to use instagram ||| app=instagram
fire up spotify ||| app=spotify
bring up my gmail ||| app=gmail
switch to the calculator ||| app=calculator
get google maps up ||| app=google maps
jump to netflix ||| app=netflix
i need to check zomato ||| app=zomato
search for cheap flights to goa ||| query=cheap flights to goa
google how to tie a tie ||| query=how to tie a tie
look up the latest cricket score ||| query=the latest cricket score
i want to find out about dengue symptoms ||| query=dengue symptoms
find me best budget laptops ||| query=best budget laptops
do a search for pizza recipe ||| query=pizza recipe
show me results for ipl points table ||| query=ipl points table
browse online for online yoga classes ||| query=online yoga classes
lookup gold rate today ||| query=gold rate today
check the web for visa requirements for dubai ||| query=visa requirements for dubai
navigate to the airport ||| place=the airport
how do i get to india gate ||| place=india gate
take me to my college ||| place=my college
i want to go to the railway station ||| place=the railway station
guide me to central mall ||| place=central mall
give me directions to koramangala ||| place=koramangala
set the destination to phoenix mall ||| place=phoenix mall
which way is the stadium ||| place=the stadium
drive me to bandra west ||| place=bandra west
show me the fastest route to jaipur ||| place=jaipur
find a petrol pump near me ||| place=petrol pump
nearest atm ||| place=atm
where can i find a pharmacy nearby ||| place=pharmacy
i need a good restaurant around here ||| place=restaurant
is there a hospital close by ||| place=hospital
show me coffee shops around me ||| place=coffee shops
where is the closest bank ||| place=bank
looking for a gym near my location ||| place=gym
get me the nearest supermarket ||| place=supermarket
any bakery nearby ||| place=bakery
whats the weather like |||
is it going to rain today |||
do i need an umbrella |||
weather in mumbai ||| city=mumbai
how hot is it outside |||
tell me the forecast for london ||| city=london
should i carry a jacket tonight |||
delhi temperature ||| city=delhi
will it be cloudy later in pune ||| city=pune
give me the weather update |||
whats the weather tomorrow |||
will it rain tomorrow |||
tomorrows forecast for delhi ||| city=delhi
do i need a jacket tomorrow |||
how cold will it be tomorrow in shimla ||| city=shimla
weather for the next day |||
is it going to be sunny tomorrow |||
tomorrow temperature in goa ||| city=goa
tell me tomorrows weather |||
should i carry an umbrella tomorrow |||
tell me about black holes ||| topic=black holes
what do you know about albert einstein ||| topic=albert einstein
i want to know about the roman empire ||| topic=the roman empire
explain photosynthesis to me ||| topic=photosynthesis
give me some facts about mount everest ||| topic=mount everest
brief me on machine learning ||| topic=machine learning
history of the taj mahal ||| topic=the taj mahal
i would like to learn more about volcanoes ||| topic=volcanoes
describe the solar system briefly ||| topic=the solar system
tell me the story of mahatma gandhi ||| topic=mahatma gandhi
play kesariya ||| query=kesariya
put on some lofi beats ||| query=lofi beats
i want to hear taylor swift ||| query=taylor swift
play old hindi songs on youtube ||| query=old hindi songs
queue up believer ||| query=believer
lets listen to arijit singh ||| query=arijit singh
how about some jazz ||| query=jazz
i am in the mood for devotional songs ||| query=devotional songs
find and play bohemian rhapsody ||| query=bohemian rhapsody
throw on relaxing music ||| query=relaxing music
set a timer for 10 minutes ||| dur=10 minutes
start a countdown of 5 minutes ||| dur=5 minutes
egg timer for 7 minutes ||| dur=7 minutes
let me know when 20 minutes are over ||| dur=20 minutes
put a timer for half an hour ||| dur=half an hour
i need a timer of 1 hour ||| dur=1 hour
tea timer for 3 minutes ||| dur=3 minutes
count down 45 seconds ||| dur=45 seconds
ping me after 15 minutes have passed ||| dur=15 minutes
20 minute timer ||| dur=20 minute
set an alarm for 6 am ||| time=6 am
wake me up at 7 30 ||| time=7 30
get me up tomorrow morning ||| time=tomorrow morning
i need to wake up at 5 ||| time=5
put an alarm at 6:30 am ||| time=6:30 am
alarm for tomorrow at 7 ||| time=tomorrow at 7
make sure i wake up at 5 am ||| time=5 am
dont let me oversleep tomorrow at 8 ||| time=tomorrow at 8
create a wake up call for 6 ||| time=6
ring me at 4 30 am ||| time=4 30 am
remind me to call mom at 6 pm ||| task=call mom ; time=6 pm
set a reminder to take medicine tomorrow morning ||| task=take medicine ; time=tomorrow morning
dont let me forget to pay the rent ||| task=pay the rent
alert me about the meeting in 30 minutes ||| task=the meeting ; time=in 30 minutes
nudge me to drink water in 2 hours ||| task=drink water ; time=in 2 hours
i need a reminder for the gym tomorrow at 6 am ||| task=the gym ; time=tomorrow at 6 am
ping me about the assignment tonight at 8 ||| task=the assignment ; time=tonight at 8
help me remember to buy milk at 5 ||| task=buy milk ; time=5
put a reminder to feed the dog at 7 pm ||| task=feed the dog ; time=7 pm
tomorrow at 9 remind me to call the bank ||| task=call the bank ; time=tomorrow at 9
take a note buy milk on the way home ||| note=buy milk on the way home
jot down the keys are in the blue drawer ||| note=the keys are in the blue drawer
remember that locker code is 4 7 2 9 ||| note=locker code is 4 7 2 9
save this in my notes parking spot b 12 ||| note=parking spot b 12
make a note idea for a new app ||| note=idea for a new app
write down meeting moved to friday ||| note=meeting moved to friday
keep in mind water bill due on the 10th ||| note=water bill due on the 10th
i want to note down tell mom about the trip ||| note=tell mom about the trip
put gym timing is 6 am in my notebook ||| note=gym timing is 6 am
type this down check the tyre pressure ||| note=check the tyre pressure
add milk to my shopping list ||| item=milk
put eggs and bread on the grocery list ||| item=eggs and bread
we ran out of sugar add it to my shopping list ||| item=sugar
i need to buy rice add it to the shopping list ||| item=rice
write onions on my groceries list ||| item=onions
include washing powder in the shopping list ||| item=washing powder
we are low on coffee put it on my grocery list ||| item=coffee
add 5 kg rice to our shopping list ||| item=5 kg rice
note toothpaste on my shopping list ||| item=toothpaste
stick bananas on the grocery list ||| item=bananas
add call the plumber to my to do list ||| item=call the plumber
put pay electricity bill on my todo list ||| item=pay electricity bill
create a task to finish report ||| item=finish report
i need to book train tickets add it to my to do list ||| item=book train tickets
write wash the car on my task list ||| item=wash the car
include renew insurance in the to do list ||| item=renew insurance
add a todo called study for exam ||| item=study for exam
put walk the dog on the chores list ||| item=walk the dog
i must submit assignment add it to my todo list ||| item=submit assignment
note down send the invoice on my tasks ||| item=send the invoice
remove milk from my shopping list ||| item=milk
cross off eggs from the grocery list ||| item=eggs
i bought bread so take it off my shopping list ||| item=bread
i dont need sugar on my list anymore ||| item=sugar
delete onions from my groceries list ||| item=onions
tick off rice on the shopping list ||| item=rice
scratch coffee off my grocery list ||| item=coffee
we already have butter remove it from the list ||| item=butter
take bananas off the shopping list ||| item=bananas
strike tomatoes from my shopping list ||| item=tomatoes
remove call the plumber from my to do list ||| item=call the plumber
i finished the report so cross it off my todo list ||| item=the report
mark wash the car as done on my task list ||| item=wash the car
delete book train tickets from the to do list ||| item=book train tickets
tick off renew insurance on the todo list ||| item=renew insurance
i completed study for exam take it off my to do list ||| item=study for exam
strike pay electricity bill from my tasks ||| item=pay electricity bill
i am done with walk the dog remove it from my list ||| item=walk the dog
scratch send the invoice off the to do list ||| item=send the invoice
check off clean the room on my todo list ||| item=clean the room
add an event dentist appointment tomorrow at 5 ||| event=dentist appointment tomorrow at 5
schedule a meeting with the landlord at 5 pm ||| event=a meeting with the landlord at 5 pm
put lunch with priya tomorrow at 1 on my calendar ||| event=lunch with priya tomorrow at 1
i have an interview at 11 am add it to my calendar ||| event=interview at 11 am
book team meeting on friday at 10 am ||| event=team meeting on friday at 10 am
create a calendar event yoga class tomorrow at 7 am ||| event=yoga class tomorrow at 7 am
block flight to delhi tomorrow morning in my schedule ||| event=flight to delhi tomorrow morning
i want to add a session called project review on monday ||| event=project review on monday
mark birthday party on saturday on my calendar ||| event=birthday party on saturday
new appointment haircut tomorrow at 6 pm ||| event=haircut tomorrow at 6 pm
"""

DETS = ("the ", "a ", "an ", "my ", "our ", "your ")


def parse():
    from textnorm import clean
    gold = {}
    for ln in RAW.strip().split("\n"):
        ph, _, rest = ln.partition("|||")
        c = clean(ph.strip())
        d = {}
        for part in rest.split(";"):
            part = part.strip()
            if part:
                k, _, v = part.partition("=")
                d[k.strip()] = clean(v.strip())
        gold[c] = d
    return gold


def norm(slot, v):
    """Lenient comparison: ignore a leading the/a/my and, for times, a leading at/for/on/by."""
    v = v.strip()
    for d in DETS:
        if v.startswith(d):
            v = v[len(d):]
            break
    if slot == "time":
        for p in ("at ", "for ", "on ", "by "):
            if v.startswith(p):
                v = v[len(p):]
                break
    if slot == "app" and v.endswith(" app"):
        v = v[:-4]
    return v


def same(pred, gold):
    pn = {k: norm(k, v) for k, v in pred.items()}
    gn = {k: norm(k, v) for k, v in gold.items()}
    return pn == gn
