package com.sjm.debatecoach.data;

import android.content.Context;

import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Flaw;
import com.sjm.debatecoach.model.Message;
import com.sjm.debatecoach.model.Report;

import java.util.ArrayList;
import java.util.List;

/**
 * 示例数据：一场完整的示例对局（2 轮人机对战 + 2 条漏洞 + 复盘报告 + 总分 76），
 * 让第一次打开应用的人不配置 AI Key 也能看到历史、回放、复盘、统计的完整效果，并可在删掉后自行重来。
 */
public final class DemoData {

    private DemoData() {
    }

    /** 写入一场示例对局，返回 session id。 */
    public static long seed(Context ctx) {
        CoachDao dao = new CoachDao(ctx);

        DebateSession s = new DebateSession();
        s.topic = "大学生应该尽早开始兼职";
        s.category = "校园";
        s.mode = "duel";
        s.userSide = "pro";
        s.level = "standard";
        long id = dao.createSession(s);

        // 第 1 轮：用户用个例论证 → AI 以反方反驳，指出以偏概全与幸存者偏差
        dao.addMessage(msg(id, 1, "user", "pro",
                "大学生应该尽早开始兼职。我表哥大二开始做家教，现在还没毕业就月入过万，所以大学生越早兼职越好。", ""));
        dao.addMessage(msg(id, 1, "ai", "con",
                "我用反方回应：你表哥的例子恰恰说明不了「越早越好」。他是做家教月入过万，那做发传单、送外卖的同学呢？只拿一个成功案例当论据，很容易被问住。", "尽量别用一个例子代替普遍结论。"));

        List<Flaw> f1 = new ArrayList<>();
        f1.add(new Flaw("pro", "以偏概全", "我表哥大二做家教月入过万",
                "用表哥一个人的经历，推出所有大学生越早兼职越好",
                "补一句范围：比如「我身边的几个同学里……」，或者换成有代表性的调查数据"));
        f1.add(new Flaw("pro", "幸存者偏差", "现在还没毕业就月入过万",
                "只看到兼职成功的人，忽略了大多数兼职收入有限甚至影响学业的同学",
                "把没成功的例子也算进来：兼职同学里有多少真的赚到钱、成绩有没有下滑"));
        dao.addFlaws(id, 1, f1);

        // 第 2 轮：用户补充理由但把话说成二选一 → AI 再反驳，指出虚假两难与无凭断言
        dao.addMessage(msg(id, 2, "user", "pro",
                "兼职能锻炼沟通能力，这是课堂上学不到的，所以兼职比上课更重要。", ""));
        dao.addMessage(msg(id, 2, "ai", "con",
                "「课堂上学不到」这句话说得太满了：小组作业、课堂展示、和老师讨论论文，哪一样不需要沟通？而且你是在说「兼职更好」，没必要把上课推到对立面。", "先把对方说得对的地方接住，再反驳。"));

        List<Flaw> f2 = new ArrayList<>();
        f2.add(new Flaw("pro", "无凭断言", "这是课堂上学不到的",
                "直接下结论，没有给出任何理由或例子",
                "换成一个具体场景：比如「我在社团谈赞助时，才第一次学会怎么跟陌生人开口」"));
        f2.add(new Flaw("pro", "虚假两难", "所以兼职比上课更重要",
                "把兼职和上课强行说成只能二选一，其实两者可以兼顾",
                "改成「兼职是对课堂的补充」，而不是「比上课更重要」"));
        dao.addFlaws(id, 2, f2);

        Report r = new Report();
        r.total = 76;
        r.logic = 72;
        r.rebuttal = 70;
        r.evidence = 65;
        r.expression = 84;
        r.strengths.add("立场明确，开篇第一句就亮出了观点");
        r.strengths.add("例子贴近自己的生活，表达流畅、口语化");
        r.improvements.add("用个例推出普遍结论，容易被「以偏概全」反驳，补充数据或更大范围的例子");
        r.improvements.add("「兼职比上课更重要」把两者说成二选一，论证空间被自己堵死");
        r.improvements.add("例子之后缺少解释：为什么表哥的经历能说明你的观点");
        r.verdict = "观点清楚、表达自然，下一步把例子换成数据，并避免把话说得太绝对。";
        dao.finishSession(id, r.toJson(), r.total);
        return id;
    }

    private static Message msg(long sessionId, int turn, String role, String side, String content, String tip) {
        Message m = new Message();
        m.sessionId = sessionId;
        m.turn = turn;
        m.role = role;
        m.side = side;
        m.content = content;
        m.tip = tip;
        return m;
    }
}