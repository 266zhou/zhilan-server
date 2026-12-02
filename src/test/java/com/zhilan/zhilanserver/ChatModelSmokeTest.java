package com.zhilan.zhilanserver;

import dev.langchain4j.model.chat.ChatLanguageModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class ChatModelSmokeTest {

    @Autowired
    private ChatLanguageModel chatLanguageModel;

    @Test
    void smokeTest() {
        String reply = chatLanguageModel.generate("用一句话介绍你自己");
        System.out.println("================ 模型回复 ================");
        System.out.println(reply);
        System.out.println("=========================================");
    }
}
