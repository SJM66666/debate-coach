package com.sjm.debatecoach.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 本地数据库：6 张表。
 * topics 辩题库 / sessions 对局 / messages 发言 / flaws 漏洞记录 / phallacies 谬误手册 / settings 设置。
 * 首次创建时写入内置辩题与谬误手册。
 */
public class DbHelper extends SQLiteOpenHelper {

    public static final String NAME = "debate_coach.db";
    public static final int VERSION = 1;

    public DbHelper(Context context) {
        super(context.getApplicationContext(), NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE topics ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT NOT NULL,"
                + "category TEXT NOT NULL DEFAULT '校园',"
                + "hint TEXT NOT NULL DEFAULT '',"
                + "builtin INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE sessions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "topic TEXT NOT NULL,"
                + "category TEXT NOT NULL DEFAULT '',"
                + "mode TEXT NOT NULL DEFAULT 'duel',"
                + "user_side TEXT NOT NULL DEFAULT 'pro',"
                + "level TEXT NOT NULL DEFAULT 'standard',"
                + "status TEXT NOT NULL DEFAULT 'ongoing',"
                + "created_at INTEGER NOT NULL,"
                + "ended_at INTEGER NOT NULL DEFAULT 0,"
                + "total_score INTEGER NOT NULL DEFAULT -1,"
                + "report TEXT NOT NULL DEFAULT '')");

        db.execSQL("CREATE TABLE messages ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "session_id INTEGER NOT NULL,"
                + "turn INTEGER NOT NULL DEFAULT 1,"
                + "role TEXT NOT NULL,"
                + "side TEXT NOT NULL DEFAULT 'pro',"
                + "content TEXT NOT NULL,"
                + "tip TEXT NOT NULL DEFAULT '',"
                + "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_messages_session ON messages(session_id)");

        db.execSQL("CREATE TABLE flaws ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "session_id INTEGER NOT NULL,"
                + "turn INTEGER NOT NULL DEFAULT 1,"
                + "speaker TEXT NOT NULL DEFAULT '',"
                + "type TEXT NOT NULL,"
                + "quote TEXT NOT NULL DEFAULT '',"
                + "reason TEXT NOT NULL DEFAULT '',"
                + "fix TEXT NOT NULL DEFAULT '',"
                + "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_flaws_session ON flaws(session_id)");

        db.execSQL("CREATE TABLE phallacies ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL UNIQUE,"
                + "en TEXT NOT NULL DEFAULT '',"
                + "definition TEXT NOT NULL,"
                + "example TEXT NOT NULL DEFAULT '',"
                + "counter TEXT NOT NULL DEFAULT '')");

        db.execSQL("CREATE TABLE settings ("
                + "key TEXT PRIMARY KEY,"
                + "value TEXT NOT NULL DEFAULT '')");

        seedTopics(db);
        seedPhallacies(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 首个版本，暂无升级路径；后续版本在此按 oldVersion 逐级迁移。
    }

    private void seedTopics(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        String[][] rows = {
                {"大学生应该尽早开始兼职", "校园", "兼职能提前接触社会，也会挤占学习时间"},
                {"人工智能会取代人类的创造力", "科技", "从写作、绘画、编程等创作场景切入"},
                {"短视频对大学生利大于弊", "生活", "碎片化获取信息，还是注意力被切碎"},
                {"大学期间应该谈恋爱", "生活", "情感成长与时间精力的权衡"},
                {"网络实名制利大于弊", "社会", "治理网络暴力与保护个人隐私的平衡"},
                {"大学应该取消期末考试", "校园", "过程性评价能否替代一考定音"},
                {"一线城市更适合年轻人发展", "社会", "机会与成本、平台与压力"},
                {"选专业应该优先看兴趣而不是就业", "校园", "兴趣驱动与就业现实的取舍"},
                {"纸质书终将被电子书取代", "科技", "阅读习惯、载体与仪式感"},
                {"朋友圈应该设置三天可见", "生活", "隐私边界与社交表达的平衡"},
                {"无人驾驶应该被鼓励上路", "科技", "技术进步与安全责任"},
                {"大学生应该独立完成小组作业", "校园", "协作能力培养与搭便车问题"},
                {"慢生活比快节奏更适合当代年轻人", "价值", "内卷背景下的生活选择"},
                {"应该鼓励大学生创业", "校园", "试错成本与机会成本的权衡"},
                {"高分应该成为大学学习的主要目标", "校园", "绩点导向与能力导向"},
                {"算法推荐利大于弊", "科技", "信息获取效率与信息茧房"},
                {"电子竞技应该被列为正式体育运动", "社会", "竞技性、职业化与传统观念的碰撞"},
                {"大学生支教利大于弊", "价值", "理想情怀与当地真实需求的平衡"}
        };
        for (String[] r : rows) {
            ContentValues v = new ContentValues();
            v.put("title", r[0]);
            v.put("category", r[1]);
            v.put("hint", r[2]);
            v.put("builtin", 1);
            v.put("created_at", now);
            db.insert("topics", null, v);
        }
    }

    private void seedPhallacies(SQLiteDatabase db) {
        String[][] rows = {
                {"以偏概全", "Hasty Generalization", "用个别、少量的例子推出普遍结论。",
                        "我室友天天打游戏还能拿奖学金，所以成绩根本不重要。",
                        "指出样本太小或不典型，要求对方给出有代表性的数据或更大范围的例子。"},
                {"循环论证", "Circular Reasoning", "把结论本身当作前提，用结论来证明结论。",
                        "这本书一定是对的，因为它里面写的都是真理。",
                        "追问前提的独立依据：除了结论本身，还有什么能证明它？"},
                {"滑坡谬误", "Slippery Slope", "没有充分依据地把第一步推演成一连串极端后果。",
                        "今天允许带手机进教室，明天就没人听课，最后大学就完了。",
                        "要求对方补出每一步之间的必然联系和发生概率，指出中间被跳过的环节。"},
                {"稻草人", "Straw Man", "把对方观点歪曲成一个更容易攻击的版本，再加以反驳。",
                        "你说要适当减少作业，意思就是主张大学生什么都不用学。",
                        "先复述对方原意，指出被偷换或夸大之处，再把讨论拉回原命题。"},
                {"诉诸权威", "Appeal to Authority", "仅因为某人有身份或名望，就认定其观点正确。",
                        "某明星都说这个专业没前途，那肯定没前途。",
                        "区分权威在该领域的专业意见和权威的个人看法，回到论据本身。"},
                {"诉诸大众", "Appeal to Popularity", "以大家都这么认为、这么做，作为观点正确的依据。",
                        "全班都选这门课，所以这门课一定值得选。",
                        "指出流行不等于正确，追问多数人选择背后的具体理由。"},
                {"人身攻击", "Ad Hominem", "攻击提出观点的人，而不是观点本身。",
                        "你自己都没拿过奖学金，有什么资格谈学习方法？",
                        "把话题拉回论点：对方是谁、做过什么，并不影响论证是否成立。"},
                {"虚假两难", "False Dilemma", "把多种可能强行说成只有两个非此即彼的选项。",
                        "要么考研，要么就没出路，你自己选吧。",
                        "指出还有第三条路（就业、创业、间隔年等），打破二选一的前提。"},
                {"错误类比", "False Analogy", "把本质不同的事物硬套同一个道理。",
                        "大学和公司一样，所以上课也应该打卡考勤发工资。",
                        "指出类比双方在关键属性上的差异，说明为什么这个类比不成立。"},
                {"因果混淆", "Correlation is not Causation", "把相关关系或先后顺序直接当成因果关系。",
                        "看短视频的学生成绩差，所以短视频导致成绩差。",
                        "指出可能存在的第三变量（自控力、作息）或反向因果，要求排除其他解释。"},
                {"偷换概念", "Equivocation", "同一个词在论证前后含义不一致。",
                        "自由就是没人管；没人管就会乱；所以自由会导致乱。",
                        "指出关键词在前后两句里含义发生了变化，要求先固定定义再论证。"},
                {"诉诸情感", "Appeal to Emotion", "用同情、恐惧或愤怒替代逻辑论证。",
                        "你忍心看着这么多同学因为考试失眠吗？所以必须取消考试。",
                        "承认情感的存在，但要求回到取消考试能否解决问题的事实与逻辑。"},
                {"幸存者偏差", "Survivorship Bias", "只看到成功者，忽略了消失的大部分样本。",
                        "比尔·盖茨辍学成了首富，所以辍学创业更靠谱。",
                        "要求把失败者的样本也纳入统计，看整体的成功率。"},
                {"无凭断言", "Unsupported Assertion", "直接下结论，没有给出任何理由或证据。",
                        "这门课根本没意义，学不到任何东西。",
                        "追问为什么：具体哪部分没意义？有什么事实或经历支撑？"},
                {"数据误用", "Misuse of Statistics", "用数字制造权威感，但数据来源、口径或对比方式有问题。",
                        "据统计 90% 的人都赞成，所以所有人都该赞成。",
                        "核对数据来源、样本范围和时间，追问百分比背后的基数与统计口径。"},
                {"断章取义", "Quote Out of Context", "截取他人或文献的一部分，脱离上下文曲解原意。",
                        "他说大学要少上课，所以我逃课也没问题。",
                        "还原完整语境和前后文，说明原话的真实含义与适用条件。"}
        };
        for (String[] r : rows) {
            ContentValues v = new ContentValues();
            v.put("name", r[0]);
            v.put("en", r[1]);
            v.put("definition", r[2]);
            v.put("example", r[3]);
            v.put("counter", r[4]);
            db.insert("phallacies", null, v);
        }
    }
}