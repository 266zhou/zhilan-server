package com.zhilan.zhilanserver.dto;


import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ChatResponse {

    private String sessionId;

    private String reply;
}
