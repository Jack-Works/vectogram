package com.vectogram.core.stickers

enum class EmojiCategory(
    val id: String,
    val icon: String,
    val displayNameZh: String,
    val displayNameEn: String,
) {
    SMILEYS_AND_PEOPLE("smileys_people", "😀", "笑脸与人物", "Smileys & People"),
    ANIMALS_AND_NATURE("animals_nature", "🐱", "动物与自然", "Animals & Nature"),
    FOOD_AND_DRINK("food_drink", "🍔", "美食与饮品", "Food & Drink"),
    ACTIVITY("activity", "⚽", "活动与运动", "Activities"),
    TRAVEL_AND_PLACES("travel_places", "✈️", "旅行与地点", "Travel & Places"),
    OBJECTS("objects", "💡", "物品", "Objects"),
    SYMBOLS("symbols", "❤️", "符号", "Symbols"),
    FLAGS("flags", "🚩", "旗帜", "Flags"),
}

data class EmojiEntry(
    val emoji: String,
    val category: EmojiCategory,
    val nameEn: String,
    val nameZh: String,
    val keywords: List<String> = emptyList(),
)

object EmojiCatalog {
    val categories: List<EmojiCategory> = EmojiCategory.entries

    val all: List<EmojiEntry> = buildList {
        // ---------------------------------------------------------------------
        // 1. Smileys & People (82)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("😀", EmojiCategory.SMILEYS_AND_PEOPLE, "grinning face", "嘿嘿笑", "smile", "happy", "笑", "开心", "微笑"),
                e("😃", EmojiCategory.SMILEYS_AND_PEOPLE, "grinning face with big eyes", "大笑", "smile", "happy", "joy", "开心", "高兴"),
                e("😄", EmojiCategory.SMILEYS_AND_PEOPLE, "grinning face with smiling eyes", "眯眼笑", "smile", "happy", "laugh", "开心", "笑脸"),
                e("😁", EmojiCategory.SMILEYS_AND_PEOPLE, "beaming face with smiling eyes", "露齿笑", "grin", "happy", "嘻嘻", "微笑"),
                e("😆", EmojiCategory.SMILEYS_AND_PEOPLE, "grinning squinting face", "斜眼笑", "laugh", "haha", "哈哈", "大笑"),
                e("😅", EmojiCategory.SMILEYS_AND_PEOPLE, "grinning face with sweat", "苦笑", "sweat", "awkward", "尴尬", "擦汗", "流汗"),
                e("🤣", EmojiCategory.SMILEYS_AND_PEOPLE, "rolling on the floor laughing", "笑得满地打滚", "rofl", "lol", "laugh", "笑哭", "爆笑"),
                e("😂", EmojiCategory.SMILEYS_AND_PEOPLE, "face with tears of joy", "笑哭", "lol", "laugh", "tears", "破涕为笑", "哈哈"),
                e("🙂", EmojiCategory.SMILEYS_AND_PEOPLE, "slightly smiling face", "微笑", "smile", "ok", "呵呵"),
                e("🙃", EmojiCategory.SMILEYS_AND_PEOPLE, "upside-down face", "倒脸", "silly", "sarcasm", "倒立", "无语"),
                e("😉", EmojiCategory.SMILEYS_AND_PEOPLE, "winking face", "眨眼", "wink", "flirt", "抛媚眼"),
                e("😊", EmojiCategory.SMILEYS_AND_PEOPLE, "smiling face with smiling eyes", "羞涩微笑", "blush", "smile", "害羞", "开心"),
                e("😇", EmojiCategory.SMILEYS_AND_PEOPLE, "smiling face with halo", "天使微笑", "angel", "innocent", "光环", "善良"),
                e("🥰", EmojiCategory.SMILEYS_AND_PEOPLE, "smiling face with hearts", "喜笑颜开", "love", "hearts", "喜欢", "爱心"),
                e("😍", EmojiCategory.SMILEYS_AND_PEOPLE, "smiling face with heart-eyes", "花痴", "love", "crush", "色", "爱慕"),
                e("🤩", EmojiCategory.SMILEYS_AND_PEOPLE, "star-struck", "好崇拜哦", "star", "excited", "星星眼", "崇拜"),
                e("😘", EmojiCategory.SMILEYS_AND_PEOPLE, "face blowing a kiss", "飞吻", "kiss", "love", "亲亲", "么么哒"),
                e("😗", EmojiCategory.SMILEYS_AND_PEOPLE, "kissing face", "亲亲", "kiss", "亲吻"),
                e("😚", EmojiCategory.SMILEYS_AND_PEOPLE, "kissing face with closed eyes", "羞涩亲亲", "kiss", "blush", "亲亲"),
                e("😋", EmojiCategory.SMILEYS_AND_PEOPLE, "face savoring food", "好吃", "yummy", "delicious", "馋", "美食"),
                e("😛", EmojiCategory.SMILEYS_AND_PEOPLE, "face with tongue", "吐舌", "tongue", "playful", "调皮"),
                e("😜", EmojiCategory.SMILEYS_AND_PEOPLE, "winking face with tongue", "单眼吐舌", "wink", "tongue", "crazy", "鬼脸", "调皮"),
                e("🤪", EmojiCategory.SMILEYS_AND_PEOPLE, "zany face", "滑稽", "crazy", "goofy", "搞笑", "发疯"),
                e("😝", EmojiCategory.SMILEYS_AND_PEOPLE, "squinting face with tongue", "眯眼吐舌", "tongue", "playful", "调皮"),
                e("🤑", EmojiCategory.SMILEYS_AND_PEOPLE, "money-mouth face", "发财", "money", "rich", "钱", "财迷"),
                e("🤗", EmojiCategory.SMILEYS_AND_PEOPLE, "hugging face", "抱抱", "hug", "warm", "拥抱"),
                e("🤭", EmojiCategory.SMILEYS_AND_PEOPLE, "face with hand over mouth", "不说", "oops", "giggle", "偷笑", "捂嘴"),
                e("🤫", EmojiCategory.SMILEYS_AND_PEOPLE, "shushing face", "安静", "shh", "quiet", "secret", "嘘", "保密"),
                e("🤔", EmojiCategory.SMILEYS_AND_PEOPLE, "thinking face", "思考", "think", "hmm", "想一想", "疑惑"),
                e("🤐", EmojiCategory.SMILEYS_AND_PEOPLE, "zipper-mouth face", "闭嘴", "zip", "secret", "silent", "保密"),
                e("🤨", EmojiCategory.SMILEYS_AND_PEOPLE, "face with raised eyebrow", "挑眉", "skeptical", "doubt", "怀疑"),
                e("😐", EmojiCategory.SMILEYS_AND_PEOPLE, "neutral face", "冷漠", "meh", "neutral", "面无表情"),
                e("😑", EmojiCategory.SMILEYS_AND_PEOPLE, "expressionless face", "无语", "blank", "meh", "无言"),
                e("😶", EmojiCategory.SMILEYS_AND_PEOPLE, "face without mouth", "沉默", "silent", "speechless", "没嘴"),
                e("😏", EmojiCategory.SMILEYS_AND_PEOPLE, "smirking face", "得意", "smirk", "sly", "坏笑", "奸笑"),
                e("😒", EmojiCategory.SMILEYS_AND_PEOPLE, "unamused face", "不高兴", "annoyed", "unamused", "鄙视", "白眼"),
                e("🙄", EmojiCategory.SMILEYS_AND_PEOPLE, "face with rolling eyes", "翻白眼", "eyeroll", "annoyed", "无语"),
                e("😬", EmojiCategory.SMILEYS_AND_PEOPLE, "grimacing face", "龇牙咧嘴", "awkward", "grimace", "尴尬"),
                e("😌", EmojiCategory.SMILEYS_AND_PEOPLE, "relieved face", "松了口气", "relieved", "calm", "安心"),
                e("😔", EmojiCategory.SMILEYS_AND_PEOPLE, "pensive face", "沉思", "sad", "pensive", "失落", "难过"),
                e("😪", EmojiCategory.SMILEYS_AND_PEOPLE, "sleepy face", "困", "sleepy", "tired", "打盹"),
                e("🤤", EmojiCategory.SMILEYS_AND_PEOPLE, "drooling face", "流口水", "drool", "hungry", "馋"),
                e("😴", EmojiCategory.SMILEYS_AND_PEOPLE, "sleeping face", "睡着了", "sleep", "zzz", "晚安", "睡觉"),
                e("😷", EmojiCategory.SMILEYS_AND_PEOPLE, "face with medical mask", "感冒", "mask", "sick", "口罩", "生病"),
                e("🤒", EmojiCategory.SMILEYS_AND_PEOPLE, "face with thermometer", "发烧", "sick", "fever", "生病"),
                e("🤕", EmojiCategory.SMILEYS_AND_PEOPLE, "face with head-bandage", "受伤", "hurt", "bandage", "绷带"),
                e("🤢", EmojiCategory.SMILEYS_AND_PEOPLE, "nauseated face", "恶心", "sick", "gross", "想吐"),
                e("🤮", EmojiCategory.SMILEYS_AND_PEOPLE, "face vomiting", "呕吐", "vomit", "sick", "吐"),
                e("🤧", EmojiCategory.SMILEYS_AND_PEOPLE, "sneezing face", "打喷嚏", "sneeze", "cold", "感冒"),
                e("🥵", EmojiCategory.SMILEYS_AND_PEOPLE, "hot face", "脸发烧", "hot", "heat", "好热"),
                e("🥶", EmojiCategory.SMILEYS_AND_PEOPLE, "cold face", "冷脸", "cold", "freezing", "好冷"),
                e("🥴", EmojiCategory.SMILEYS_AND_PEOPLE, "woozy face", "头昏眼花", "dizzy", "drunk", "晕"),
                e("😵", EmojiCategory.SMILEYS_AND_PEOPLE, "face with crossed-out eyes", "晕头转向", "dizzy", "dead", "晕倒"),
                e("🤯", EmojiCategory.SMILEYS_AND_PEOPLE, "exploding head", "爆炸头", "mindblown", "shock", "震惊", "炸裂"),
                e("🤠", EmojiCategory.SMILEYS_AND_PEOPLE, "cowboy hat face", "牛仔", "cowboy", "hat", "西部"),
                e("🥳", EmojiCategory.SMILEYS_AND_PEOPLE, "partying face", "聚会笑脸", "party", "celebrate", "birthday", "庆祝", "派对"),
                e("😎", EmojiCategory.SMILEYS_AND_PEOPLE, "smiling face with sunglasses", "墨镜笑脸", "cool", "sunglasses", "酷", "帅"),
                e("🤓", EmojiCategory.SMILEYS_AND_PEOPLE, "nerd face", "书呆子", "nerd", "glasses", "学霸", "眼镜"),
                e("🧐", EmojiCategory.SMILEYS_AND_PEOPLE, "face with monocle", "单片眼镜", "monocle", "inspect", "观察", "仔细"),
                e("😕", EmojiCategory.SMILEYS_AND_PEOPLE, "confused face", "困扰", "confused", "迷惑"),
                e("😟", EmojiCategory.SMILEYS_AND_PEOPLE, "worried face", "担心", "worried", "anxious", "忧虑"),
                e("😮", EmojiCategory.SMILEYS_AND_PEOPLE, "face with open mouth", "吃惊", "wow", "surprised", "惊讶"),
                e("😯", EmojiCategory.SMILEYS_AND_PEOPLE, "hushed face", "缄默", "surprised", "shocked", "震惊"),
                e("😲", EmojiCategory.SMILEYS_AND_PEOPLE, "astonished face", "震惊", "astonished", "shock", "惊呆"),
                e("😳", EmojiCategory.SMILEYS_AND_PEOPLE, "flushed face", "脸红", "embarrassed", "shy", "害羞"),
                e("🥺", EmojiCategory.SMILEYS_AND_PEOPLE, "pleading face", "恳求", "puppy", "please", "委屈", "求求"),
                e("😢", EmojiCategory.SMILEYS_AND_PEOPLE, "crying face", "哭", "cry", "sad", "tear", "难过", "伤心"),
                e("😭", EmojiCategory.SMILEYS_AND_PEOPLE, "loudly crying face", "放声大哭", "sob", "cry", "sad", "大哭", "呜呜"),
                e("😱", EmojiCategory.SMILEYS_AND_PEOPLE, "face screaming in fear", "吓死了", "scream", "fear", "scared", "尖叫", "害怕"),
                e("😤", EmojiCategory.SMILEYS_AND_PEOPLE, "face with steam from nose", "傲慢", "angry", "huff", "生气", "哼"),
                e("😡", EmojiCategory.SMILEYS_AND_PEOPLE, "pouting face", "怒火中烧", "angry", "mad", "rage", "愤怒", "生气"),
                e("🤬", EmojiCategory.SMILEYS_AND_PEOPLE, "face with symbols on mouth", "嘴上有符号的脸", "swear", "curse", "angry", "骂人", "暴怒"),
                e("😈", EmojiCategory.SMILEYS_AND_PEOPLE, "smiling face with horns", "恶魔微笑", "devil", "evil", "坏笑"),
                e("💀", EmojiCategory.SMILEYS_AND_PEOPLE, "skull", "头骨", "dead", "skeleton", "骷髅"),
                e("💩", EmojiCategory.SMILEYS_AND_PEOPLE, "pile of poo", "大便", "poop", "shit", "便便"),
                e("🤡", EmojiCategory.SMILEYS_AND_PEOPLE, "clown face", "小丑", "clown", "joker", "小丑竟是我自己"),
                e("👻", EmojiCategory.SMILEYS_AND_PEOPLE, "ghost", "鬼", "halloween", "spooky", "幽灵"),
                e("👽", EmojiCategory.SMILEYS_AND_PEOPLE, "alien", "外星人", "ufo", "space", "外星"),
                e("🤖", EmojiCategory.SMILEYS_AND_PEOPLE, "robot", "机器人", "bot", "ai", "智能"),
                e("👋", EmojiCategory.SMILEYS_AND_PEOPLE, "waving hand", "挥手", "hello", "bye", "hi", "你好", "再见"),
                e("👌", EmojiCategory.SMILEYS_AND_PEOPLE, "ok hand", "OK手势", "ok", "good", "好的", "没问题"),
                e("✌️", EmojiCategory.SMILEYS_AND_PEOPLE, "victory hand", "胜利手势", "peace", "victory", "耶", "剪刀手"),
                e("👍", EmojiCategory.SMILEYS_AND_PEOPLE, "thumbs up", "点赞", "like", "good", "yes", "赞", "棒", "强"),
                e("👎", EmojiCategory.SMILEYS_AND_PEOPLE, "thumbs down", "踩", "dislike", "bad", "no", "差评"),
                e("👏", EmojiCategory.SMILEYS_AND_PEOPLE, "clapping hands", "鼓掌", "clap", "applause", "bravo", "拍手"),
                e("🙏", EmojiCategory.SMILEYS_AND_PEOPLE, "folded hands", "双手合十", "please", "thanks", "pray", "感谢", "拜托", "祈祷"),
                e("🤝", EmojiCategory.SMILEYS_AND_PEOPLE, "handshake", "握手", "deal", "agree", "合作"),
                e("💪", EmojiCategory.SMILEYS_AND_PEOPLE, "flexed biceps", "肌肉", "strong", "muscle", "gym", "加油", "力量"),
                e("👀", EmojiCategory.SMILEYS_AND_PEOPLE, "eyes", "双眼", "look", "see", "watch", "围观", "看"),
                e("🫶", EmojiCategory.SMILEYS_AND_PEOPLE, "heart hands", "比心", "love", "heart", "爱你"),
            ),
        )

        // ---------------------------------------------------------------------
        // 2. Animals & Nature (46)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("🐶", EmojiCategory.ANIMALS_AND_NATURE, "dog face", "狗", "dog", "puppy", "pet", "小狗", "狗狗"),
                e("🐱", EmojiCategory.ANIMALS_AND_NATURE, "cat face", "猫", "cat", "kitty", "pet", "小猫", "猫咪"),
                e("🐭", EmojiCategory.ANIMALS_AND_NATURE, "mouse face", "老鼠", "mouse", "rat", "小老鼠"),
                e("🐹", EmojiCategory.ANIMALS_AND_NATURE, "hamster", "仓鼠", "hamster", "pet", "萌宠"),
                e("🐰", EmojiCategory.ANIMALS_AND_NATURE, "rabbit face", "兔子", "rabbit", "bunny", "小兔"),
                e("🦊", EmojiCategory.ANIMALS_AND_NATURE, "fox", "狐狸", "fox", "动物"),
                e("🐻", EmojiCategory.ANIMALS_AND_NATURE, "bear", "熊", "bear", "小熊"),
                e("🐼", EmojiCategory.ANIMALS_AND_NATURE, "panda", "熊猫", "panda", "china", "国宝"),
                e("🐨", EmojiCategory.ANIMALS_AND_NATURE, "koala", "考拉", "koala", "树袋熊"),
                e("🐯", EmojiCategory.ANIMALS_AND_NATURE, "tiger face", "老虎", "tiger", "虎"),
                e("🦁", EmojiCategory.ANIMALS_AND_NATURE, "lion", "狮子", "lion", "狮"),
                e("🐮", EmojiCategory.ANIMALS_AND_NATURE, "cow face", "奶牛", "cow", "牛"),
                e("🐷", EmojiCategory.ANIMALS_AND_NATURE, "pig face", "猪", "pig", "小猪"),
                e("🐸", EmojiCategory.ANIMALS_AND_NATURE, "frog", "青蛙", "frog", "蛙"),
                e("🐵", EmojiCategory.ANIMALS_AND_NATURE, "monkey face", "猴子", "monkey", "猴"),
                e("🐔", EmojiCategory.ANIMALS_AND_NATURE, "chicken", "鸡", "chicken", "bird", "小鸡"),
                e("🐧", EmojiCategory.ANIMALS_AND_NATURE, "penguin", "企鹅", "penguin", "linux", "南极"),
                e("🐦", EmojiCategory.ANIMALS_AND_NATURE, "bird", "鸟", "bird", "小鸟"),
                e("🦆", EmojiCategory.ANIMALS_AND_NATURE, "duck", "鸭子", "duck", "小鸭"),
                e("🦅", EmojiCategory.ANIMALS_AND_NATURE, "eagle", "老鹰", "eagle", "鹰"),
                e("🦉", EmojiCategory.ANIMALS_AND_NATURE, "owl", "猫头鹰", "owl", "夜猫子"),
                e("🐺", EmojiCategory.ANIMALS_AND_NATURE, "wolf", "狼", "wolf", "野狼"),
                e("🐴", EmojiCategory.ANIMALS_AND_NATURE, "horse face", "马", "horse", "小马"),
                e("🦄", EmojiCategory.ANIMALS_AND_NATURE, "unicorn", "独角兽", "unicorn", "magic", "神兽"),
                e("🐝", EmojiCategory.ANIMALS_AND_NATURE, "honeybee", "蜜蜂", "bee", "honey", "蜂"),
                e("🦋", EmojiCategory.ANIMALS_AND_NATURE, "butterfly", "蝴蝶", "butterfly", "蝶"),
                e("🐢", EmojiCategory.ANIMALS_AND_NATURE, "turtle", "乌龟", "turtle", "slow", "龟"),
                e("🐍", EmojiCategory.ANIMALS_AND_NATURE, "snake", "蛇", "snake", "python"),
                e("🦖", EmojiCategory.ANIMALS_AND_NATURE, "t-rex", "霸王龙", "dinosaur", "dino", "恐龙"),
                e("🐙", EmojiCategory.ANIMALS_AND_NATURE, "octopus", "章鱼", "octopus", "八爪鱼"),
                e("🐬", EmojiCategory.ANIMALS_AND_NATURE, "dolphin", "海豚", "dolphin", "ocean"),
                e("🐳", EmojiCategory.ANIMALS_AND_NATURE, "spouting whale", "鲸鱼", "whale", "docker", "海洋"),
                e("🦈", EmojiCategory.ANIMALS_AND_NATURE, "shark", "鲨鱼", "shark", "ocean"),
                e("🌸", EmojiCategory.ANIMALS_AND_NATURE, "cherry blossom", "樱花", "sakura", "flower", "spring", "花"),
                e("🌹", EmojiCategory.ANIMALS_AND_NATURE, "rose", "玫瑰", "rose", "flower", "love", "花"),
                e("🌻", EmojiCategory.ANIMALS_AND_NATURE, "sunflower", "向日葵", "sunflower", "sun", "花"),
                e("🍀", EmojiCategory.ANIMALS_AND_NATURE, "four leaf clover", "四叶草", "lucky", "clover", "幸运"),
                e("🌵", EmojiCategory.ANIMALS_AND_NATURE, "cactus", "仙人掌", "cactus", "desert", "植物"),
                e("🌴", EmojiCategory.ANIMALS_AND_NATURE, "palm tree", "棕榈树", "palm", "beach", "椰子树"),
                e("🍁", EmojiCategory.ANIMALS_AND_NATURE, "maple leaf", "枫叶", "autumn", "fall", "秋天"),
                e("☀️", EmojiCategory.ANIMALS_AND_NATURE, "sun", "太阳", "sunny", "weather", "晴天", "阳光"),
                e("🌙", EmojiCategory.ANIMALS_AND_NATURE, "crescent moon", "弯月", "moon", "night", "月亮", "晚安"),
                e("⭐", EmojiCategory.ANIMALS_AND_NATURE, "star", "星星", "star", "favorite", "星"),
                e("🌈", EmojiCategory.ANIMALS_AND_NATURE, "rainbow", "彩虹", "rainbow", "colorful", "雨后"),
                e("🌧️", EmojiCategory.ANIMALS_AND_NATURE, "cloud with rain", "下雨", "rain", "weather", "雨天"),
                e("❄️", EmojiCategory.ANIMALS_AND_NATURE, "snowflake", "雪花", "snow", "winter", "cold", "冬天"),
            ),
        )

        // ---------------------------------------------------------------------
        // 3. Food & Drink (44)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("🍎", EmojiCategory.FOOD_AND_DRINK, "red apple", "红苹果", "apple", "fruit", "苹果", "水果"),
                e("🍐", EmojiCategory.FOOD_AND_DRINK, "pear", "梨", "pear", "fruit", "水果"),
                e("🍊", EmojiCategory.FOOD_AND_DRINK, "tangerine", "橘子", "orange", "fruit", "橙子"),
                e("🍋", EmojiCategory.FOOD_AND_DRINK, "lemon", "柠檬", "lemon", "sour", "酸"),
                e("🍌", EmojiCategory.FOOD_AND_DRINK, "banana", "香蕉", "banana", "fruit"),
                e("🍉", EmojiCategory.FOOD_AND_DRINK, "watermelon", "西瓜", "watermelon", "summer", "吃瓜"),
                e("🍇", EmojiCategory.FOOD_AND_DRINK, "grapes", "葡萄", "grape", "fruit"),
                e("🍓", EmojiCategory.FOOD_AND_DRINK, "strawberry", "草莓", "strawberry", "berry"),
                e("🍒", EmojiCategory.FOOD_AND_DRINK, "cherries", "樱桃", "cherry", "车厘子"),
                e("🍑", EmojiCategory.FOOD_AND_DRINK, "peach", "桃子", "peach", "水蜜桃"),
                e("🥭", EmojiCategory.FOOD_AND_DRINK, "mango", "芒果", "mango", "fruit"),
                e("🍍", EmojiCategory.FOOD_AND_DRINK, "pineapple", "菠萝", "pineapple", "凤梨"),
                e("🥑", EmojiCategory.FOOD_AND_DRINK, "avocado", "牛油果", "avocado", "healthy"),
                e("🍅", EmojiCategory.FOOD_AND_DRINK, "tomato", "西红柿", "tomato", "番茄"),
                e("🌽", EmojiCategory.FOOD_AND_DRINK, "ear of corn", "玉米", "corn", "vegetable"),
                e("🥕", EmojiCategory.FOOD_AND_DRINK, "carrot", "胡萝卜", "carrot", "vegetable"),
                e("🍞", EmojiCategory.FOOD_AND_DRINK, "bread", "面包", "bread", "toast", "早餐"),
                e("🥐", EmojiCategory.FOOD_AND_DRINK, "croissant", "牛角包", "croissant", "bakery", "可颂"),
                e("🧀", EmojiCategory.FOOD_AND_DRINK, "cheese wedge", "奶酪", "cheese", "芝士"),
                e("🥚", EmojiCategory.FOOD_AND_DRINK, "egg", "鸡蛋", "egg", "蛋"),
                e("🍔", EmojiCategory.FOOD_AND_DRINK, "hamburger", "汉堡", "burger", "fastfood", "快餐"),
                e("🍟", EmojiCategory.FOOD_AND_DRINK, "french fries", "薯条", "fries", "fastfood"),
                e("🍕", EmojiCategory.FOOD_AND_DRINK, "pizza", "披萨", "pizza", "food", "比萨"),
                e("🌭", EmojiCategory.FOOD_AND_DRINK, "hot dog", "热狗", "hotdog", "fastfood"),
                e("🥪", EmojiCategory.FOOD_AND_DRINK, "sandwich", "三明治", "sandwich", "lunch"),
                e("🌮", EmojiCategory.FOOD_AND_DRINK, "taco", "墨西哥卷饼", "taco", "mexican"),
                e("🍜", EmojiCategory.FOOD_AND_DRINK, "steaming bowl", "拉面", "ramen", "noodles", "面条"),
                e("🍝", EmojiCategory.FOOD_AND_DRINK, "spaghetti", "意大利面", "pasta", "spaghetti", "意面"),
                e("🍣", EmojiCategory.FOOD_AND_DRINK, "sushi", "寿司", "sushi", "japanese", "日料"),
                e("🥟", EmojiCategory.FOOD_AND_DRINK, "dumpling", "饺子", "dumpling", "chinese", "水饺"),
                e("🍚", EmojiCategory.FOOD_AND_DRINK, "cooked rice", "米饭", "rice", "干饭"),
                e("🍖", EmojiCategory.FOOD_AND_DRINK, "meat on bone", "排骨", "meat", "肉"),
                e("🍗", EmojiCategory.FOOD_AND_DRINK, "poultry leg", "鸡腿", "chicken", "大鸡腿", "加鸡腿"),
                e("🍦", EmojiCategory.FOOD_AND_DRINK, "soft ice cream", "冰淇淋", "icecream", "dessert", "甜筒"),
                e("🍩", EmojiCategory.FOOD_AND_DRINK, "doughnut", "甜甜圈", "donut", "sweet"),
                e("🍪", EmojiCategory.FOOD_AND_DRINK, "cookie", "饼干", "cookie", "曲奇"),
                e("🎂", EmojiCategory.FOOD_AND_DRINK, "birthday cake", "生日蛋糕", "cake", "birthday", "蛋糕"),
                e("🍰", EmojiCategory.FOOD_AND_DRINK, "shortcake", "蛋糕", "cake", "dessert", "甜点"),
                e("🍫", EmojiCategory.FOOD_AND_DRINK, "chocolate bar", "巧克力", "chocolate", "sweet"),
                e("☕", EmojiCategory.FOOD_AND_DRINK, "hot beverage", "咖啡", "coffee", "tea", "cafe", "热饮", "提神"),
                e("🍵", EmojiCategory.FOOD_AND_DRINK, "teacup without handle", "绿茶", "tea", "matcha", "茶"),
                e("🧋", EmojiCategory.FOOD_AND_DRINK, "bubble tea", "珍珠奶茶", "boba", "milk tea", "奶茶"),
                e("🍺", EmojiCategory.FOOD_AND_DRINK, "beer mug", "啤酒", "beer", "cheers", "干杯"),
                e("🍷", EmojiCategory.FOOD_AND_DRINK, "wine glass", "红酒", "wine", "drink", "葡萄酒"),
            ),
        )

        // ---------------------------------------------------------------------
        // 4. Activities (36)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("⚽", EmojiCategory.ACTIVITY, "soccer ball", "足球", "soccer", "football", "sport", "运动"),
                e("🏀", EmojiCategory.ACTIVITY, "basketball", "篮球", "basketball", "sport", "球"),
                e("🏈", EmojiCategory.ACTIVITY, "american football", "橄榄球", "football", "sport"),
                e("⚾", EmojiCategory.ACTIVITY, "baseball", "棒球", "baseball", "sport"),
                e("🎾", EmojiCategory.ACTIVITY, "tennis", "网球", "tennis", "sport"),
                e("🏐", EmojiCategory.ACTIVITY, "volleyball", "排球", "volleyball", "sport"),
                e("🏓", EmojiCategory.ACTIVITY, "ping pong", "乒乓球", "table tennis", "pingpong", "国球"),
                e("🏸", EmojiCategory.ACTIVITY, "badminton", "羽毛球", "badminton", "sport"),
                e("🥊", EmojiCategory.ACTIVITY, "boxing glove", "拳击", "boxing", "fight"),
                e("⛳", EmojiCategory.ACTIVITY, "flag in hole", "高尔夫", "golf", "sport"),
                e("⛸️", EmojiCategory.ACTIVITY, "ice skate", "滑冰", "skating", "winter"),
                e("🎿", EmojiCategory.ACTIVITY, "skis", "滑雪", "ski", "snow"),
                e("🏊", EmojiCategory.ACTIVITY, "person swimming", "游泳", "swim", "pool"),
                e("🚴", EmojiCategory.ACTIVITY, "person biking", "骑行", "bike", "cycling", "自行车"),
                e("🏃", EmojiCategory.ACTIVITY, "person running", "跑步", "run", "running", "健身"),
                e("🧘", EmojiCategory.ACTIVITY, "person in lotus position", "瑜伽", "yoga", "meditation", "冥想"),
                e("🏆", EmojiCategory.ACTIVITY, "trophy", "奖杯", "win", "champion", "award", "冠军", "胜利"),
                e("🥇", EmojiCategory.ACTIVITY, "1st place medal", "金牌", "gold", "first", "winner", "第一"),
                e("🥈", EmojiCategory.ACTIVITY, "2nd place medal", "银牌", "silver", "second", "第二"),
                e("🥉", EmojiCategory.ACTIVITY, "3rd place medal", "铜牌", "bronze", "third", "第三"),
                e("🎯", EmojiCategory.ACTIVITY, "bullseye", "命中靶心", "target", "goal", "目标", "精准"),
                e("🎮", EmojiCategory.ACTIVITY, "video game", "游戏手柄", "game", "gaming", "controller", "打游戏"),
                e("🕹️", EmojiCategory.ACTIVITY, "joystick", "游戏摇杆", "arcade", "game", "街机"),
                e("🎲", EmojiCategory.ACTIVITY, "game die", "骰子", "dice", "luck", "随机"),
                e("🧩", EmojiCategory.ACTIVITY, "puzzle piece", "拼图", "puzzle", "jigsaw"),
                e("♟️", EmojiCategory.ACTIVITY, "chess pawn", "国际象棋", "chess", "boardgame", "象棋"),
                e("🎨", EmojiCategory.ACTIVITY, "artist palette", "调色板", "art", "paint", "design", "画画", "艺术"),
                e("🎬", EmojiCategory.ACTIVITY, "clapper board", "场记板", "movie", "film", "cinema", "电影"),
                e("🎤", EmojiCategory.ACTIVITY, "microphone", "麦克风", "mic", "sing", "karaoke", "唱歌", "K歌"),
                e("🎧", EmojiCategory.ACTIVITY, "headphone", "耳机", "music", "audio", "听歌", "音乐"),
                e("🎸", EmojiCategory.ACTIVITY, "guitar", "吉他", "music", "rock", "乐器"),
                e("🎹", EmojiCategory.ACTIVITY, "musical keyboard", "钢琴", "piano", "music", "键盘"),
                e("🎉", EmojiCategory.ACTIVITY, "party popper", "拉炮彩带", "party", "tada", "congrats", "庆祝", "恭喜"),
                e("🎊", EmojiCategory.ACTIVITY, "confetti ball", "五彩纸屑", "celebrate", "party", "庆典"),
                e("🎈", EmojiCategory.ACTIVITY, "balloon", "气球", "party", "birthday"),
                e("🎁", EmojiCategory.ACTIVITY, "wrapped gift", "礼物", "gift", "present", "惊喜"),
            ),
        )

        // ---------------------------------------------------------------------
        // 5. Travel & Places (36)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("🚗", EmojiCategory.TRAVEL_AND_PLACES, "automobile", "汽车", "car", "drive", "开车", "小车"),
                e("🚕", EmojiCategory.TRAVEL_AND_PLACES, "taxi", "出租车", "taxi", "cab", "打车"),
                e("🚌", EmojiCategory.TRAVEL_AND_PLACES, "bus", "公交车", "bus", "transit", "巴士"),
                e("🚑", EmojiCategory.TRAVEL_AND_PLACES, "ambulance", "救护车", "ambulance", "emergency", "医院"),
                e("🚒", EmojiCategory.TRAVEL_AND_PLACES, "fire engine", "消防车", "firetruck", "emergency"),
                e("🚓", EmojiCategory.TRAVEL_AND_PLACES, "police car", "警车", "police", "cop"),
                e("🚲", EmojiCategory.TRAVEL_AND_PLACES, "bicycle", "自行车", "bike", "单车"),
                e("🏍️", EmojiCategory.TRAVEL_AND_PLACES, "motorcycle", "摩托车", "moto", "摩托"),
                e("🚄", EmojiCategory.TRAVEL_AND_PLACES, "high-speed train", "高铁", "train", "bullet", "火车"),
                e("🚇", EmojiCategory.TRAVEL_AND_PLACES, "metro", "地铁", "subway", "metro", "轨交"),
                e("✈️", EmojiCategory.TRAVEL_AND_PLACES, "airplane", "飞机", "plane", "flight", "travel", "旅行", "航班"),
                e("🚀", EmojiCategory.TRAVEL_AND_PLACES, "rocket", "火箭", "rocket", "launch", "space", "fast", "发射", "起飞"),
                e("🛸", EmojiCategory.TRAVEL_AND_PLACES, "flying saucer", "飞碟", "ufo", "alien", "外星飞船"),
                e("🚁", EmojiCategory.TRAVEL_AND_PLACES, "helicopter", "直升机", "helicopter", "chopper"),
                e("⛵", EmojiCategory.TRAVEL_AND_PLACES, "sailboat", "帆船", "boat", "sail", "船"),
                e("🚢", EmojiCategory.TRAVEL_AND_PLACES, "ship", "轮船", "ship", "cruise", "邮轮"),
                e("⚓", EmojiCategory.TRAVEL_AND_PLACES, "anchor", "锚", "anchor", "sea", "船锚"),
                e("⛽", EmojiCategory.TRAVEL_AND_PLACES, "fuel pump", "加油站", "gas", "fuel", "加油"),
                e("🚦", EmojiCategory.TRAVEL_AND_PLACES, "vertical traffic light", "红绿灯", "traffic", "signal"),
                e("🗺️", EmojiCategory.TRAVEL_AND_PLACES, "world map", "世界地图", "map", "travel", "地图"),
                e("🧭", EmojiCategory.TRAVEL_AND_PLACES, "compass", "指南针", "compass", "navigation", "方向"),
                e("🏠", EmojiCategory.TRAVEL_AND_PLACES, "house", "房子", "home", "house", "家"),
                e("🏢", EmojiCategory.TRAVEL_AND_PLACES, "office building", "办公楼", "office", "work", "公司"),
                e("🏥", EmojiCategory.TRAVEL_AND_PLACES, "hospital", "医院", "hospital", "medical"),
                e("🏫", EmojiCategory.TRAVEL_AND_PLACES, "school", "学校", "school", "study", "校园"),
                e("🏨", EmojiCategory.TRAVEL_AND_PLACES, "hotel", "酒店", "hotel", "旅馆"),
                e("🏰", EmojiCategory.TRAVEL_AND_PLACES, "castle", "城堡", "castle", "palace"),
                e("🗼", EmojiCategory.TRAVEL_AND_PLACES, "tokyo tower", "东京塔", "tower", "japan", "塔"),
                e("🗽", EmojiCategory.TRAVEL_AND_PLACES, "statue of liberty", "自由女神像", "liberty", "ny", "美国"),
                e("⛰️", EmojiCategory.TRAVEL_AND_PLACES, "mountain", "山", "mountain", "hike", "爬山"),
                e("🌋", EmojiCategory.TRAVEL_AND_PLACES, "volcano", "火山", "volcano", "lava"),
                e("🏖️", EmojiCategory.TRAVEL_AND_PLACES, "beach with umbrella", "海滩", "beach", "vacation", "度假"),
                e("🏕️", EmojiCategory.TRAVEL_AND_PLACES, "camping", "露营", "camp", "tent", "帐篷"),
                e("🌃", EmojiCategory.TRAVEL_AND_PLACES, "night with stars", "夜晚星空", "night", "city", "夜景"),
                e("🌅", EmojiCategory.TRAVEL_AND_PLACES, "sunrise", "日出", "morning", "sunrise", "早安"),
                e("🌍", EmojiCategory.TRAVEL_AND_PLACES, "globe showing europe-africa", "地球", "earth", "world", "global", "世界"),
            ),
        )

        // ---------------------------------------------------------------------
        // 6. Objects (40)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("📱", EmojiCategory.OBJECTS, "mobile phone", "手机", "phone", "smartphone", "android", "移动电话"),
                e("💻", EmojiCategory.OBJECTS, "laptop", "笔记本电脑", "computer", "pc", "code", "dev", "电脑", "编程"),
                e("🖥️", EmojiCategory.OBJECTS, "desktop computer", "台式电脑", "desktop", "monitor", "显示器"),
                e("⌨️", EmojiCategory.OBJECTS, "keyboard", "键盘", "keyboard", "type", "打字"),
                e("🖨️", EmojiCategory.OBJECTS, "printer", "打印机", "printer", "office"),
                e("📷", EmojiCategory.OBJECTS, "camera", "相机", "photo", "camera", "拍照", "摄影"),
                e("📹", EmojiCategory.OBJECTS, "video camera", "摄像机", "video", "record", "录像"),
                e("📺", EmojiCategory.OBJECTS, "television", "电视", "tv", "show"),
                e("🔋", EmojiCategory.OBJECTS, "battery", "电池", "battery", "power", "电量"),
                e("🔌", EmojiCategory.OBJECTS, "electric plug", "插头", "plug", "power", "充电"),
                e("💡", EmojiCategory.OBJECTS, "light bulb", "灯泡", "idea", "light", "灵感", "主意"),
                e("🔦", EmojiCategory.OBJECTS, "flashlight", "手电筒", "torch", "light"),
                e("📚", EmojiCategory.OBJECTS, "books", "书籍", "book", "study", "read", "学习", "读书"),
                e("📖", EmojiCategory.OBJECTS, "open book", "打开的书", "read", "book", "阅读"),
                e("📝", EmojiCategory.OBJECTS, "memo", "备忘录", "note", "write", "笔记", "记录"),
                e("✏️", EmojiCategory.OBJECTS, "pencil", "铅笔", "edit", "write", "编辑"),
                e("📎", EmojiCategory.OBJECTS, "paperclip", "回形针", "attach", "attachment", "附件"),
                e("📌", EmojiCategory.OBJECTS, "pushpin", "图钉", "pin", "置顶"),
                e("📅", EmojiCategory.OBJECTS, "calendar", "日历", "date", "schedule", "日程"),
                e("📁", EmojiCategory.OBJECTS, "file folder", "文件夹", "folder", "files", "目录"),
                e("📧", EmojiCategory.OBJECTS, "e-mail", "电子邮件", "email", "mail", "邮件"),
                e("📦", EmojiCategory.OBJECTS, "package", "包裹", "box", "delivery", "快递"),
                e("🔒", EmojiCategory.OBJECTS, "locked", "锁", "lock", "secure", "privacy", "e2ee", "加密", "安全"),
                e("🔓", EmojiCategory.OBJECTS, "unlocked", "开锁", "unlock", "open", "解锁"),
                e("🔑", EmojiCategory.OBJECTS, "key", "钥匙", "key", "password", "secret", "密钥"),
                e("🛡️", EmojiCategory.OBJECTS, "shield", "盾牌", "security", "protect", "safe", "防护", "安全"),
                e("🔨", EmojiCategory.OBJECTS, "hammer", "锤子", "tool", "build", "工具"),
                e("🔧", EmojiCategory.OBJECTS, "wrench", "扳手", "fix", "settings", "tool", "修理"),
                e("⚙️", EmojiCategory.OBJECTS, "gear", "齿轮", "settings", "config", "设置"),
                e("🧪", EmojiCategory.OBJECTS, "test tube", "试管", "science", "lab", "test", "实验"),
                e("💊", EmojiCategory.OBJECTS, "pill", "药丸", "medicine", "health", "吃药"),
                e("💰", EmojiCategory.OBJECTS, "money bag", "钱袋", "money", "rich", "cash", "赚钱"),
                e("💳", EmojiCategory.OBJECTS, "credit card", "信用卡", "pay", "card", "支付"),
                e("💎", EmojiCategory.OBJECTS, "gem stone", "宝石", "diamond", "gem", "钻石"),
                e("⏰", EmojiCategory.OBJECTS, "alarm clock", "闹钟", "clock", "time", "alarm", "时间"),
                e("⏳", EmojiCategory.OBJECTS, "hourglass not done", "沙漏", "wait", "time", "loading", "等待"),
                e("🔔", EmojiCategory.OBJECTS, "bell", "铃铛", "notification", "alert", "通知", "提醒"),
                e("🔕", EmojiCategory.OBJECTS, "bell with slash", "静音", "mute", "silent", "免打扰"),
                e("🔍", EmojiCategory.OBJECTS, "magnifying glass tilted left", "放大镜", "search", "find", "搜索", "查找"),
                e("🗑️", EmojiCategory.OBJECTS, "wastebasket", "垃圾桶", "trash", "delete", "删除"),
            ),
        )

        // ---------------------------------------------------------------------
        // 7. Symbols (40)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("❤️", EmojiCategory.SYMBOLS, "red heart", "红心", "love", "heart", "like", "爱", "喜欢", "爱心"),
                e("🧡", EmojiCategory.SYMBOLS, "orange heart", "橙心", "heart", "love", "爱心"),
                e("💛", EmojiCategory.SYMBOLS, "yellow heart", "黄心", "heart", "love", "爱心"),
                e("💚", EmojiCategory.SYMBOLS, "green heart", "绿心", "heart", "love", "爱心"),
                e("💙", EmojiCategory.SYMBOLS, "blue heart", "蓝心", "heart", "love", "telegram", "爱心"),
                e("💜", EmojiCategory.SYMBOLS, "purple heart", "紫心", "heart", "love", "爱心"),
                e("🖤", EmojiCategory.SYMBOLS, "black heart", "黑心", "heart", "dark"),
                e("🤍", EmojiCategory.SYMBOLS, "white heart", "白心", "heart", "pure"),
                e("💔", EmojiCategory.SYMBOLS, "broken heart", "心碎", "sad", "heartbreak", "伤心"),
                e("❤️‍🔥", EmojiCategory.SYMBOLS, "heart on fire", "热恋的心", "passion", "love", "火热"),
                e("💕", EmojiCategory.SYMBOLS, "two hearts", "两颗心", "love", "hearts", "爱心"),
                e("💖", EmojiCategory.SYMBOLS, "sparkling heart", "闪亮的心", "love", "sparkle", "心动"),
                e("💯", EmojiCategory.SYMBOLS, "hundred points", "一百分", "100", "perfect", "满分", "完美"),
                e("🔥", EmojiCategory.SYMBOLS, "fire", "火", "hot", "lit", "flame", "火热", "太棒了"),
                e("✨", EmojiCategory.SYMBOLS, "sparkles", "闪光", "sparkle", "magic", "shine", "闪亮", "星光"),
                e("⚡", EmojiCategory.SYMBOLS, "high voltage", "闪电", "lightning", "fast", "electric", "快速"),
                e("💥", EmojiCategory.SYMBOLS, "collision", "碰撞", "boom", "explode", "爆炸"),
                e("💫", EmojiCategory.SYMBOLS, "dizzy", "头晕", "star", "magic", "流星"),
                e("💬", EmojiCategory.SYMBOLS, "speech balloon", "对话气泡", "chat", "message", "talk", "聊天", "消息"),
                e("💭", EmojiCategory.SYMBOLS, "thought balloon", "想法气泡", "think", "idea", "想法"),
                e("💤", EmojiCategory.SYMBOLS, "zzz", "呼呼大睡", "sleep", "tired", "睡觉"),
                e("✅", EmojiCategory.SYMBOLS, "check mark button", "勾选", "check", "done", "ok", "yes", "完成", "通过"),
                e("❌", EmojiCategory.SYMBOLS, "cross mark", "叉号", "no", "wrong", "cancel", "error", "错误", "取消"),
                e("⚠️", EmojiCategory.SYMBOLS, "warning", "警告", "alert", "caution", "注意"),
                e("🚫", EmojiCategory.SYMBOLS, "prohibited", "禁止", "ban", "forbidden", "no", "不可"),
                e("❓", EmojiCategory.SYMBOLS, "red question mark", "问号", "question", "help", "疑问"),
                e("❗", EmojiCategory.SYMBOLS, "red exclamation mark", "感叹号", "important", "alert", "重要"),
                e("➕", EmojiCategory.SYMBOLS, "plus", "加号", "add", "plus", "新增"),
                e("➖", EmojiCategory.SYMBOLS, "minus", "减号", "remove", "minus", "减少"),
                e("➡️", EmojiCategory.SYMBOLS, "right arrow", "右箭头", "arrow", "next", "向右"),
                e("⬅️", EmojiCategory.SYMBOLS, "left arrow", "左箭头", "arrow", "back", "向左"),
                e("⬆️", EmojiCategory.SYMBOLS, "up arrow", "上箭头", "arrow", "up", "向上"),
                e("⬇️", EmojiCategory.SYMBOLS, "down arrow", "下箭头", "arrow", "down", "向下"),
                e("🔄", EmojiCategory.SYMBOLS, "counterclockwise arrows button", "刷新", "refresh", "sync", "同步"),
                e("🎵", EmojiCategory.SYMBOLS, "musical note", "音符", "music", "song", "音乐"),
                e("🎶", EmojiCategory.SYMBOLS, "musical notes", "多个音符", "music", "melody", "旋律"),
                e("🔴", EmojiCategory.SYMBOLS, "red circle", "红圆", "red", "dot", "红点"),
                e("🟢", EmojiCategory.SYMBOLS, "green circle", "绿圆", "green", "online", "在线"),
                e("🔵", EmojiCategory.SYMBOLS, "blue circle", "蓝圆", "blue", "dot"),
                e("♻️", EmojiCategory.SYMBOLS, "recycling symbol", "回收标志", "recycle", "eco", "环保"),
            ),
        )

        // ---------------------------------------------------------------------
        // 8. Flags (32)
        // ---------------------------------------------------------------------
        addAll(
            listOf(
                e("🚩", EmojiCategory.FLAGS, "triangular flag", "三角旗", "flag", "red flag", "旗帜", "立flag"),
                e("🏁", EmojiCategory.FLAGS, "chequered flag", "格子旗", "race", "finish", "终点"),
                e("🏳️", EmojiCategory.FLAGS, "white flag", "白旗", "surrender", "投降"),
                e("🏴", EmojiCategory.FLAGS, "black flag", "黑旗", "flag"),
                e("🏳️‍🌈", EmojiCategory.FLAGS, "rainbow flag", "彩虹旗", "pride", "rainbow"),
                e("🇨🇳", EmojiCategory.FLAGS, "flag china", "中国", "cn", "china", "prc", "中国国旗"),
                e("🇭🇰", EmojiCategory.FLAGS, "flag hong kong", "中国香港", "hk", "hongkong", "香港"),
                e("🇲🇴", EmojiCategory.FLAGS, "flag macao", "中国澳门", "mo", "macau", "澳门"),
                e("🇹🇼", EmojiCategory.FLAGS, "flag taiwan", "中国台湾", "tw", "taiwan", "台湾"),
                e("🇺🇸", EmojiCategory.FLAGS, "flag united states", "美国", "us", "usa", "america", "美国国旗"),
                e("🇬🇧", EmojiCategory.FLAGS, "flag united kingdom", "英国", "uk", "britain", "england", "英国国旗"),
                e("🇯🇵", EmojiCategory.FLAGS, "flag japan", "日本", "jp", "japan", "日本国旗"),
                e("🇰🇷", EmojiCategory.FLAGS, "flag south korea", "韩国", "kr", "korea", "韩国国旗"),
                e("🇫🇷", EmojiCategory.FLAGS, "flag france", "法国", "fr", "france", "法国国旗"),
                e("🇩🇪", EmojiCategory.FLAGS, "flag germany", "德国", "de", "germany", "德国国旗"),
                e("🇮🇹", EmojiCategory.FLAGS, "flag italy", "意大利", "it", "italy"),
                e("🇪🇸", EmojiCategory.FLAGS, "flag spain", "西班牙", "es", "spain"),
                e("🇷🇺", EmojiCategory.FLAGS, "flag russia", "俄罗斯", "ru", "russia"),
                e("🇨🇦", EmojiCategory.FLAGS, "flag canada", "加拿大", "ca", "canada"),
                e("🇦🇺", EmojiCategory.FLAGS, "flag australia", "澳大利亚", "au", "australia", "澳洲"),
                e("🇸🇬", EmojiCategory.FLAGS, "flag singapore", "新加坡", "sg", "singapore"),
                e("🇲🇾", EmojiCategory.FLAGS, "flag malaysia", "马来西亚", "my", "malaysia"),
                e("🇹🇭", EmojiCategory.FLAGS, "flag thailand", "泰国", "th", "thailand"),
                e("🇻🇳", EmojiCategory.FLAGS, "flag vietnam", "越南", "vn", "vietnam"),
                e("🇮🇳", EmojiCategory.FLAGS, "flag india", "印度", "in", "india"),
                e("🇧🇷", EmojiCategory.FLAGS, "flag brazil", "巴西", "br", "brazil"),
                e("🇲🇽", EmojiCategory.FLAGS, "flag mexico", "墨西哥", "mx", "mexico"),
                e("🇳🇱", EmojiCategory.FLAGS, "flag netherlands", "荷兰", "nl", "netherlands"),
                e("🇨🇭", EmojiCategory.FLAGS, "flag switzerland", "瑞士", "ch", "switzerland"),
                e("🇸🇪", EmojiCategory.FLAGS, "flag sweden", "瑞典", "se", "sweden"),
                e("🇺🇦", EmojiCategory.FLAGS, "flag ukraine", "乌克兰", "ua", "ukraine"),
                e("🇪🇺", EmojiCategory.FLAGS, "flag european union", "欧盟", "eu", "europe"),
            ),
        )
    }.distinctBy { it.emoji }

    private val categoryMap: Map<EmojiCategory, List<EmojiEntry>> = all.groupBy { it.category }

    fun byCategory(category: EmojiCategory): List<EmojiEntry> {
        return categoryMap[category].orEmpty()
    }

    /**
     * Bilingual (Chinese & English) keyword search over the Emoji catalog.
     * Supports direct emoji lookup, multi-token matching, and relevance ranking.
     */
    fun search(query: String, limit: Int = 60): List<EmojiEntry> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return emptyList()

        val tokens = normalized.split(Regex("\\s+")).filter { it.isNotEmpty() }

        return all.mapNotNull { entry ->
            val score = computeScore(entry, normalized, tokens)
            if (score > 0) entry to score else null
        }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private fun computeScore(
        entry: EmojiEntry,
        fullQuery: String,
        tokens: List<String>,
    ): Int {
        if (entry.emoji == fullQuery) return 100

        val nameEn = entry.nameEn.lowercase()
        val nameZh = entry.nameZh.lowercase()
        val lowerKeywords = entry.keywords.map { it.lowercase() }

        // Exact match on name or keyword
        if (nameEn == fullQuery || nameZh == fullQuery || fullQuery in lowerKeywords) {
            return 90
        }

        // Prefix match
        if (nameEn.startsWith(fullQuery) || nameZh.startsWith(fullQuery) ||
            lowerKeywords.any { it.startsWith(fullQuery) }
        ) {
            return 75
        }

        // Substring match on full query
        if (nameEn.contains(fullQuery) || nameZh.contains(fullQuery) ||
            lowerKeywords.any { it.contains(fullQuery) }
        ) {
            return 60
        }

        // Multi-token match: all tokens must match at least one searchable field
        if (tokens.size > 1) {
            val searchable = buildString {
                append(nameEn)
                append(' ')
                append(nameZh)
                for (kw in lowerKeywords) {
                    append(' ')
                    append(kw)
                }
            }
            if (tokens.all { searchable.contains(it) }) {
                return 45
            }
        }

        return 0
    }

    private fun e(
        emoji: String,
        category: EmojiCategory,
        nameEn: String,
        nameZh: String,
        vararg keywords: String,
    ): EmojiEntry = EmojiEntry(
        emoji = emoji,
        category = category,
        nameEn = nameEn,
        nameZh = nameZh,
        keywords = keywords.toList(),
    )
}
