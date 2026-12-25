package com.aiworldengine.modules.scenario.application;

/** A fixed answer in the model's format, so generation can be demonstrated without a model. */
final class SampleScenario {
    static final String JSON = """
            {
              "title": "Getting a Library Card",
              "summary": "Practice applying for a library card and borrowing a book.",
              "topic": "library",
              "background": "You have just moved to a new city. You walk into the public library to get a card.",
              "learnerRole": "New resident",
              "aiRole": "Librarian",
              "communicationGoal": "Get a library card and find out how long you can keep a book.",
              "openingText": "Hello, welcome to the City Library. What can I do for you?",
              "tasks": [
                {"key": "requestedCard", "label": "说明想办借书证", "description": "The learner asks for a library card.",
                 "example": "I'd like to get a library card, please.", "keywords": ["library card", "get a card", "apply"]},
                {"key": "gaveAddress", "label": "提供住址", "description": "The learner gives an address.",
                 "example": "I live at 25 Green Street.", "keywords": ["i live", "my address", "street", "road"]},
                {"key": "askedLoanPeriod", "label": "询问借阅期限", "description": "The learner asks how long a book can be kept.",
                 "example": "How long can I keep the books?", "keywords": ["how long", "return", "due"]}
              ],
              "prep": [
                {"kind": "word", "content": "library card", "meaning": "借书证", "note": "I'd like to get a library card."},
                {"kind": "word", "content": "borrow", "meaning": "借入", "note": "How many books can I borrow?"},
                {"kind": "word", "content": "due date", "meaning": "到期日", "note": "The due date is on the receipt."},
                {"kind": "word", "content": "renew", "meaning": "续借", "note": "Can I renew this book online?"},
                {"kind": "sentence", "content": "How long can I keep the books?", "meaning": "书可以借多久？", "note": "询问期限时用 How long。"},
                {"kind": "sentence", "content": "Can I renew it online?", "meaning": "可以在网上续借吗？", "note": "it 指前面说到的书。"},
                {"kind": "culture", "content": "办证常需住址证明", "note": "英美的公共图书馆通常免费办证，但会要求出示能证明住址的文件，例如水电账单。"}
              ]
            }
            """;

    private SampleScenario() {
    }
}
