"""Word pools that fill the <slot> placeholders in training phrases (all already in cleaned form)."""
import random

# multi-word names must stay together, so build the list explicitly
SINGLE = """mom dad mummy papa mama bro sis brother sister wife husband boss grandma grandpa nani nana dadi dada uncle aunty
aunt cousin bestie doctor dentist landlord driver teacher principal manager sir madam rahul priya amit neha rohit sneha
vikram anjali arjun kavya karan pooja deepak meera sanjay ritu manish divya akash nisha varun swati gaurav isha harsh
tanvi yash simran aditya shruti kunal pallavi nikhil ananya rajesh sunita john david sarah emma michael lisa james anna
robert maria chris emily daniel laura mark jessica tom kate alex sam didi bhaiya bhai chintu golu bunty pinky munna
guddu raju babu sonu monu tinku pappu dolly rinku tina ravi sita gita lata mohan suresh ramesh mahesh dinesh kiran""".split()
DOUBLE = ["rahul sharma", "priya singh", "amit kumar", "dr mehta", "dr gupta", "john smith", "sarah khan", "uncle raj",
          "aunty sunita", "mr verma", "mrs iyer", "raj uncle", "rohan bhai", "mom home", "dad office", "ravi from work",
          "mom mobile", "papa mobile", "neha di", "sunil sir", "anita madam", "the plumber", "the electrician", "my wife",
          "my mom", "my dad", "my boss", "my brother", "my sister", "my friend rahul"]

SYL = ["ra", "vi", "ka", "ni", "sha", "mi", "ta", "lo", "ve", "ju", "pa", "su", "ma", "ri", "ke", "no", "ba", "di", "go",
       "han", "zan", "lin", "mar", "kal", "sen", "dev", "ran", "tim", "bel", "yo", "zu", "fa", "ho", "qui", "lu"]


def fake_word(rng, lo=2, hi=3):
    return "".join(rng.choice(SYL) for _ in range(rng.randint(lo, hi)))


APPS = """whatsapp youtube instagram camera calculator gmail chrome maps spotify settings phone messages gallery clock calendar
facebook twitter telegram snapchat amazon flipkart paytm phonepe zomato swiggy uber ola netflix hotstar files notes
contacts photos drive meet zoom linkedin reddit discord pinterest truecaller shazam duolingo kindle audible wynk gaana
jiosaavn myntra meesho bigbasket blinkit zepto irctc redbus makemytrip cred groww zerodha google|google pay|play store|prime video|
amazon prime|youtube music|google maps|google photos|google drive|google meet|google translate|google lens|voice recorder|
file manager|sound recorder|screen recorder|clock app|weather app|news app|play games|ms word|microsoft teams|mx player|vlc|
shareit|snapseed|canva|picsart|capcut|inshorts|dailyhunt|moj|josh|sharechat|bumble|tinder|hike|signal|skype|slack|notion|
tiktok|wikipedia|translate|stopwatch|compass|torch app|flashlight app|downloads|my files|e mail|email""".replace("\n", " ").split("|")
APPS = [a for chunk in APPS for a in (chunk.split() if chunk.count(" ") > 2 else [chunk.strip()])]
APPS = sorted(set(a.strip() for a in APPS if a.strip()))

CITIES = """delhi mumbai bangalore chennai kolkata pune hyderabad jaipur ahmedabad lucknow goa surat nagpur patna bhopal indore
chandigarh kochi mysore agra varanasi amritsar shimla manali noida gurgaon london paris tokyo dubai singapore sydney toronto
berlin rome madrid moscow beijing seoul bangkok cairo istanbul|new york|new delhi|los angeles|san francisco|hong kong|
navi mumbai|greater noida|kuala lumpur|abu dhabi|cape town|las vegas|buenos aires|mexico city|tel aviv""".replace("\n", " ").split("|")
CITIES = [c for chunk in CITIES for c in (chunk.split() if chunk.count(" ") > 2 else [chunk])]
CITIES = sorted(set(c.strip() for c in CITIES if c.strip()))

PLACES = ["home", "work", "office", "the airport", "railway station", "city hospital", "india gate", "mg road",
          "central mall", "nearest metro station", "delhi airport", "taj mahal", "my college", "the bus stand",
          "connaught place", "marine drive", "red fort", "gateway of india", "sector 18 noida", "koramangala",
          "bandra west", "jaipur", "agra", "the market", "grandmas house", "my school", "the temple", "city park",
          "lodhi garden", "the stadium", "phoenix mall", "kempegowda airport", "howrah station", "lalbagh", "juhu beach",
          "my friends place", "the gym", "church street", "hazratganj", "the zoo", "the beach", "airport terminal 3",
          "new delhi railway station", "the city centre", "anna nagar", "salt lake", "banjara hills", "vasant kunj",
          "dlf mall", "the post office", "the collector office", "bangalore", "manali", "rishikesh", "goa"]

NEAR = ["petrol pump", "atm", "restaurant", "hospital", "pharmacy", "medical store", "coffee shop", "supermarket",
        "gas station", "pizza place", "bank", "temple", "hotel", "mall", "police station", "bus stop", "bakery", "gym",
        "park", "movie theatre", "cafe", "grocery store", "clinic", "ev charging station", "salon", "mechanic",
        "public toilet", "parking", "dhaba", "sweet shop", "vegetable market", "mobile shop", "book store", "chemist",
        "tea stall", "ice cream shop", "fuel station", "hardware store", "tailor", "laundry", "petrol bunk", "cinema hall",
        "mosque", "church", "gurudwara", "school", "dentist", "eye doctor", "pet shop", "car wash", "indian restaurant",
        "chinese restaurant", "biryani place", "juice shop"]

MSGS = ["i will be late", "call me back", "happy birthday", "i am on my way", "where are you", "dinner is ready",
        "see you tomorrow", "ok", "thanks", "i reached home", "ill call you later", "good morning", "good night",
        "come home soon", "i am running late", "reply when free", "meeting is at 5", "are you coming", "lets meet tomorrow",
        "i love you", "happy anniversary", "get well soon", "congratulations", "i am in a meeting", "send me the address",
        "please call me", "i miss you", "wait for me", "i will be there in 10 minutes", "bring some milk on the way",
        "dont forget the keys", "the party is at 8", "i am outside", "pick up the kids", "what are you doing",
        "can we talk later", "sorry i missed your call", "ill be home by 9", "great job", "see you at the station",
        "thank you so much", "take care", "lunch is ready", "i will call you tonight", "the file is on my desk",
        "check your email", "sorry for the delay", "let me know when you reach", "we are leaving now",
        "the meeting got postponed", "buy some bread", "i am waiting downstairs", "all the best", "safe journey"]

SHOP_ITEMS = ["milk", "eggs", "bread", "rice", "onions", "tomatoes", "washing powder", "toothpaste", "paracetamol",
              "coffee", "sugar", "butter", "chips", "diapers", "batteries", "light bulbs", "potatoes", "bananas",
              "apples", "curd", "paneer", "atta", "cooking oil", "salt", "tea", "biscuits", "soap", "shampoo",
              "tissue paper", "cheese", "chocolate", "mangoes", "ice cream", "dal", "ghee", "spinach", "lemons",
              "coriander", "chicken", "fish", "flour", "noodles", "ketchup", "juice", "water bottles", "dish soap",
              "cleaning spray", "garbage bags", "bread and butter", "milk and eggs", "tomatoes and onions",
              "rice and dal", "sugar and tea", "apples and bananas", "two litres of milk", "a dozen eggs",
              "1 kg of sugar", "5 kg rice", "3 packets of biscuits", "a loaf of bread", "fresh vegetables",
              "olive oil", "pasta", "cereal", "detergent", "face wash", "razor blades", "sanitary pads", "cat food"]

TODO_ITEMS = ["call the plumber", "pay electricity bill", "book train tickets", "finish report", "buy gift",
              "clean the room", "water the plants", "renew insurance", "submit assignment", "visit the dentist",
              "pay credit card bill", "wash the car", "fix the tap", "send the invoice", "prepare slides",
              "study for exam", "go to the bank", "update resume", "call the landlord", "buy movie tickets",
              "take out the trash", "charge the power bank", "return library books", "reply to emails",
              "plan the trip", "pick up the parcel", "recharge the phone", "do laundry", "cook dinner", "iron clothes",
              "walk the dog", "book a doctor appointment", "file taxes", "change bedsheets", "take medicine",
              "organize the files", "back up the phone", "write the essay", "practice guitar", "meditate", "go for a run",
              "call mom", "email the professor", "buy a birthday cake", "pay the school fees", "feed the cat"]

TASKS = ["call mom", "take medicine", "pay the rent", "drink water", "submit the assignment", "buy milk",
         "go to the gym", "feed the dog", "send the email", "water the plants", "meet john", "pick up the kids",
         "charge the phone", "turn off the stove", "call the bank", "take the dog out", "attend the meeting",
         "pay the electricity bill", "book the tickets", "take a walk", "stretch", "check the oven", "call dad",
         "buy groceries", "return the book", "wish priya happy birthday", "send the report", "do the laundry",
         "start cooking", "leave for the airport", "log in to the class", "take vitamins", "sign the form",
         "call the doctor", "message rahul", "join the zoom call", "lock the door", "take out the garbage",
         "pick up the laundry", "fill the water bottle", "pay the bills", "check the mail", "call the plumber",
         "get the car serviced", "bring the documents", "buy a gift", "walk the dog", "study", "go to sleep",
         "have lunch", "attend the class", "talk to the manager", "renew the subscription", "take a break"]

TIMES = ["at 6 pm", "at 7 30 am", "tomorrow at 9", "in 10 minutes", "tonight at 8", "at 5", "on friday at 10 am",
         "tomorrow morning", "at noon", "in 2 hours", "tomorrow at 6 30 pm", "at 6:30", "at 9 am", "at 4 pm",
         "in 30 minutes", "in 1 hour", "tomorrow evening", "on monday at 8 am", "at 8 30 pm", "at midnight",
         "tomorrow at 7 am", "tonight at 9 30", "in 15 minutes", "at 3 pm", "this evening at 6", "at 11 am",
         "on sunday at 5 pm", "in 5 minutes", "at 10", "tomorrow at 5 30", "at 12 pm", "in 45 minutes",
         "at 7 oclock", "in the morning", "tomorrow at noon", "on saturday morning", "at 2 30 pm", "at 6 am",
         "day after tomorrow at 9", "in 3 hours", "tonight", "tomorrow", "at 8 pm", "at 1 pm", "in 20 minutes",
         "tomorrow night at 10", "at half past 6", "at quarter to 8", "at 5:45 pm", "next friday at 4 pm"]

DURS = ["10 minutes", "5 minutes", "1 hour", "30 seconds", "2 hours", "1 hour 30 minutes", "half an hour", "45 minutes",
        "15 minutes", "20 minutes", "90 minutes", "1 minute", "2 minutes", "3 minutes", "25 minutes", "40 seconds",
        "an hour", "a minute", "1 and a half hours", "50 minutes", "35 minutes", "7 minutes", "12 minutes", "8 minutes",
        "2 hours 15 minutes", "1 hour 15 minutes", "60 seconds", "90 seconds", "4 minutes", "6 minutes", "55 minutes",
        "10 min", "5 mins", "2 hrs", "an hour and a half", "half hour", "20 secs", "3 hours", "18 minutes", "45 seconds"]

ALARM_TIMES = ["6 am", "7 30", "6:30 am", "5 pm", "tomorrow at 7", "tomorrow morning", "at 6 in the morning",
               "on monday at 8", "at noon", "5 30 am", "7 am", "at 5 am", "at 4 30 am", "6", "8 15 am", "tomorrow at 6 am",
               "at 9 pm", "5 am", "at 6 30", "tomorrow at 5 30 am", "at 7 am on friday", "in 20 minutes", "at 3 pm",
               "10 pm", "at 5 45 am", "at quarter to 6", "at half past 5", "tomorrow at 8", "at 6 oclock", "at 11 pm",
               "at 4 am", "on sunday at 9 am", "at 7:15", "at 5:30 pm", "at 1 30 pm", "day after tomorrow at 6",
               "at 7 30 in the morning", "at 8 in the morning", "tonight at 11", "at 2 am"]

NOTES = ["buy milk on the way home", "the wifi password is hello123", "call the plumber about the leak",
         "meeting moved to friday", "idea for a new app", "moms birthday gift ideas", "parking spot b 12",
         "pay the rent by the 5th", "book recommendations from priya", "the keys are in the blue drawer",
         "doctor said to rest for 3 days", "locker code is 4 7 2 9", "return the charger to amit", "ask dad about the loan",
         "movie to watch inception", "gym timing is 6 am", "bring umbrella tomorrow", "flight leaves at 9 pm",
         "recipe use less salt", "grandmas phone number is on the fridge", "buy a new phone cover", "pick up dry cleaning",
         "interesting podcast about space", "email the client before noon", "visit the new cafe near office",
         "check the tyre pressure", "water bill due on the 10th", "send photos to uncle", "learn 5 new words daily",
         "tell mom about the trip"]

EVENTS = ["dentist appointment tomorrow at 5", "team meeting on friday at 10 am", "birthday party on saturday",
          "lunch with priya tomorrow at 1", "doctor appointment at 4 pm", "project review on monday",
          "flight to delhi tomorrow morning", "yoga class tomorrow at 7 am", "dinner with parents tonight at 8",
          "interview at 11 am", "exam on thursday", "call with the client at 3 pm", "anniversary dinner on sunday",
          "parent teacher meeting on saturday at 10", "haircut tomorrow at 6 pm", "cricket match on sunday at 4",
          "train to pune on monday at 7 am", "wedding on 15th", "sprint planning tomorrow at 11", "gym session at 6 am",
          "college farewell on friday", "movie night on saturday at 8", "vaccination on monday at 9 am",
          "meeting with the landlord at 5 pm", "family get together on sunday", "bank visit tomorrow at 11 am",
          "client presentation at 2 pm", "football practice on tuesday at 5", "dance class on wednesday at 6 pm"]

SEARCH_Q = ["cheap flights to goa", "best phones under 20000", "how to tie a tie", "latest cricket score", "pizza recipe",
            "python tutorial for beginners", "nearest passport office", "symptoms of dengue", "how to lose weight",
            "iphone 15 price in india", "train timetable delhi to jaipur", "best budget laptops", "how to make tea",
            "movie showtimes today", "ipl points table", "how to save a pdf", "result of class 12 board exam",
            "online yoga classes", "diwali dates", "how to change a flat tyre", "gold rate today", "diabetes diet plan",
            "learn spanish online", "best places to visit in kerala", "whatsapp tricks", "how to apply for pan card",
            "new bollywood movies", "free online courses", "tallest buildings in the world", "how to cook biryani",
            "electric cars in india", "latest news", "stock market today", "how to reset router", "easy home workouts",
            "amazon sale offers", "visa requirements for dubai", "birthday gift ideas for mom", "how to learn guitar",
            "stand up comedy videos", "how to write a resume", "sunrise time tomorrow", "cheap hotels near me in goa",
            "laptop repair shops", "meaning of serendipity", "flight status 6e 204", "cricket world cup schedule",
            "dog training tips", "yoga for back pain", "currency converter dollars to rupees"]

TOPICS = ["albert einstein", "black holes", "the moon", "photosynthesis", "taj mahal", "machine learning",
          "world war 2", "mount everest", "the roman empire", "mahatma gandhi", "climate change", "the solar system",
          "bitcoin", "the french revolution", "artificial intelligence", "dinosaurs", "the great wall of china",
          "quantum physics", "ayurveda", "the internet", "isaac newton", "the amazon rainforest", "democracy",
          "the human heart", "volcanoes", "ancient egypt", "the big bang", "elon musk", "apj abdul kalam", "the ganges",
          "nikola tesla", "the olympic games", "renewable energy", "the periodic table", "shakespeare", "the pyramids",
          "chandrayaan", "the cold war", "yoga", "cricket", "the himalayas", "gravity", "dna", "mars", "the sun",
          "honey bees", "the stock market", "blockchain", "vitamin d", "the mughal empire", "tigers"]

MUSIC = ["arijit singh songs", "kesariya", "shape of you", "lofi beats", "workout music", "old hindi songs",
         "taylor swift", "relaxing music", "baby shark", "bollywood hits", "ed sheeran", "punjabi songs",
         "devotional songs", "bohemian rhapsody", "cooking videos", "sidhu moose wala", "kk songs", "believer",
         "tum hi ho", "shreya ghoshal", "jazz", "classical music", "rock classics", "sleep music", "party songs",
         "ar rahman hits", "english songs", "the weeknd", "coldplay", "hanuman chalisa", "yoga music", "road trip songs",
         "retro songs", "kishore kumar", "morning bhajans", "dua lipa", "rap", "instrumental music", "trending songs",
         "ghazals", "nature sounds", "birthday song", "my favourite playlist", "top 50 songs", "sad songs", "love songs",
         "arijit singh", "badshah", "anirudh hits", "blinding lights"]


def pools():
    return {
        "name": SINGLE + DOUBLE, "app": APPS, "city": CITIES, "place": PLACES, "near": NEAR, "msg": MSGS,
        "item": SHOP_ITEMS, "todo": TODO_ITEMS, "task": TASKS, "time": TIMES, "atime": ALARM_TIMES, "dur": DURS,
        "note": NOTES, "event": EVENTS, "query": SEARCH_Q, "topic": TOPICS, "music": MUSIC,
    }


if __name__ == "__main__":
    p = pools()
    for k, v in p.items():
        print(k, len(v), v[:5])
