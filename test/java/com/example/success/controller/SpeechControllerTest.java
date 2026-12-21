package com.example.success.controller;

import com.example.success.speech.SpeechToTextClient;
import com.example.success.speech.SpeechUnavailableException;
import com.example.success.speech.WavFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full application context with only the speech engine replaced, so no whisper.cpp is needed. */
@SpringBootTest
@AutoConfigureMockMvc
class SpeechControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SpeechToTextClient speech;

    private static MockMultipartFile audio(byte[] bytes) {
        return new MockMultipartFile("audio", "audio.wav", "audio/wav", bytes);
    }

    @Test
    void returnsTranscript() throws Exception {
        when(speech.transcribe(any())).thenReturn(" I like gardening. ");
        mvc.perform(multipart("/api/v1/transcribe").file(audio(WavFixtures.valid())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("I like gardening."));
    }

    @Test
    void silenceReturnsEmptyText() throws Exception {
        when(speech.transcribe(any())).thenReturn(" [BLANK_AUDIO]");
        mvc.perform(multipart("/api/v1/transcribe").file(audio(WavFixtures.valid())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value(""));
    }

    @Test
    void nonWavIsRejected() throws Exception {
        mvc.perform(multipart("/api/v1/transcribe").file(audio(new byte[500])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("WAV")));
    }

    @Test
    void missingAudioPartIsRejected() throws Exception {
        mvc.perform(multipart("/api/v1/transcribe"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void engineOutageReturns503WithFriendlyMessage() throws Exception {
        when(speech.transcribe(any())).thenThrow(new SpeechUnavailableException("whisper.cpp is unreachable"));
        mvc.perform(multipart("/api/v1/transcribe").file(audio(WavFixtures.valid())))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value(containsString("try again")))
                .andExpect(content().string(not(containsString("whisper"))));
    }
}
