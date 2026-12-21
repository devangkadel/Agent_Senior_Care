package com.example.success.controller;

import com.example.success.dto.TranscribeResponse;
import com.example.success.speech.InvalidAudioException;
import com.example.success.speech.SpeechService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Voice input: turns a short recording into text. The text is returned only; it is not sent to the chat agent. */
@RestController
@RequestMapping(path = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class SpeechController {

    private final SpeechService speechService;

    @PostMapping(path = "/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TranscribeResponse transcribe(@RequestPart("audio") MultipartFile audio) {
        try {
            return new TranscribeResponse(speechService.transcribe(audio.getBytes()));
        } catch (IOException e) {
            throw new InvalidAudioException("The audio could not be read.");
        }
    }
}
