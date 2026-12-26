package com.aiworldengine.modules.scenario.application;

/** A fixed answer in the model's format, so generation can be demonstrated without a model. */
final class SampleScenario {
    static final String JSON = """
            {
              "title":"办借书证","place":"library",
              "level": "A2",
              "topic": "library",
              "focus": "tone",
              "summary": "Practice applying for a library card and borrowing a book.",
              "background": "You have just moved to a new city. You walk into the public library to get a card.",
              "learnerRole": "New resident",
              "aiRole": "Librarian",
              "communicationGoal": "Get a library card and find out how long you can keep a book.",
              "boundary": "只聊办证、借书、还书和图书馆的服务。不替学习者写作业，也不谈和图书馆无关的事。",
              "openings": {
                "basic": "Hello! Welcome to the library. Can I help you?",
                "middle": "Hello, welcome to the City Library. Are you looking for something, or would you like to join?",
                "high": "Good morning, and welcome to the City Library. You look as if you're new here. What brings you in today?"
              },
              "tasks": [
                {"key": "requestedCard", "label": "说明想办借书证", "description": "学习者说出想办一张借书证。",
                 "example": "I'd like to get a library card, please."},
                {"key": "gaveAddress", "label": "提供住址", "description": "学习者说出自己的住址。",
                 "example": "I live at 25 Green Street."},
                {"key": "askedLoanPeriod", "label": "询问借阅期限", "description": "学习者问书可以借多久。",
                 "example": "How long can I keep the books?"}
              ],
              "surprises": ["办证的机器坏了，只能先发一张临时的纸卡。", "学习者想借的那本书已经被别人预约了。"],
              "prep": [
                {"kind": "word", "content": "library card", "meaning": "借书证", "note": "I'd like to get a library card."},
                {"kind": "word", "content": "borrow", "meaning": "借入", "note": "How many books can I borrow?", "band": "basic"},
                {"kind": "word", "content": "address", "meaning": "住址", "note": "What is your address?", "band": "basic"},
                {"kind": "word", "content": "due date", "meaning": "到期日", "note": "The due date is on the receipt.", "band": "middle"},
                {"kind": "word", "content": "renew", "meaning": "续借", "note": "Can I renew this book online?", "band": "middle"},
                {"kind": "word", "content": "overdue", "meaning": "逾期的", "note": "There is a small charge for overdue books.", "band": "high"},
                {"kind": "word", "content": "proof of address", "meaning": "住址证明", "note": "Would a phone bill do as proof of address?", "band": "high"},
                {"kind": "sentence", "content": "Can I have a library card, please?", "meaning": "请给我办一张借书证好吗？", "note": "请求时在句末加 please。", "band": "basic"},
                {"kind": "sentence", "content": "How long can I keep the books?", "meaning": "书可以借多久？", "note": "询问期限时用 How long。"},
                {"kind": "sentence", "content": "Can I renew it online if I need more time?", "meaning": "如果需要更多时间，可以在网上续借吗？", "note": "用 if 说明在什么情况下。", "band": "middle"},
                {"kind": "sentence", "content": "Would it be possible to extend the loan if nobody has reserved it?", "meaning": "如果没有人预约，可以延长借期吗？", "note": "Would it be possible to 比 Can I 更委婉。", "band": "high"},
                {"kind": "culture", "content": "办证常需住址证明", "note": "英美的公共图书馆通常免费办证，但会要求出示能证明住址的文件，例如水电账单。"}
              ]
            }
            """;

    private SampleScenario() {
    }
}
