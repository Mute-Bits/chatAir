package com.theokanning.openai.completion.chat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Created by flyun on 2023/12/15.
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChatGMessagePart{

    @JsonProperty("text")
    private String text;
    @JsonProperty("thought")
    private boolean thought;
    @JsonProperty("thoughtSignature")
    private String thoughtSignature;
    @JsonProperty("inline_data")
    private ChatGMessagePartInnerData inline_data;

}
