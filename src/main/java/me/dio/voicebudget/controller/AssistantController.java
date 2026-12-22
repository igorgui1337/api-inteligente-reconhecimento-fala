package me.dio.voicebudget.controller;

import me.dio.voicebudget.service.VoiceAssistantService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/assistant")
public class AssistantController {

    private final VoiceAssistantService assistant;

    public AssistantController(VoiceAssistantService assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/text")
    public TextAnswer text(@RequestBody TextCommand command) {
        return new TextAnswer(assistant.answer(command.message()));
    }

    /**
     * Recebe o áudio do comando de voz, transcreve, executa a intenção
     * via Tool Calling e devolve a transcrição junto da resposta.
     */
    @PostMapping(value = "/voice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VoiceAssistantService.VoiceAnswer voice(@RequestParam("audio") MultipartFile audio) throws IOException {
        return assistant.answerVoice(new ByteArrayResource(audio.getBytes()) {
            @Override
            public String getFilename() {
                return audio.getOriginalFilename() == null ? "audio.mp3" : audio.getOriginalFilename();
            }
        });
    }

    /**
     * Mesmo fluxo de voz, mas a resposta final volta como áudio MP3
     * (Text-to-Speech), pronta para ser tocada no cliente.
     */
    @PostMapping(value = "/voice/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = "audio/mpeg")
    public ResponseEntity<byte[]> voiceAudio(@RequestParam("audio") MultipartFile audio) throws IOException {
        VoiceAssistantService.VoiceAnswer result = voice(audio);
        byte[] speech = assistant.speak(result.answer());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .header("Content-Disposition", "attachment; filename=\"resposta.mp3\"")
                .body(speech);
    }

    public record TextCommand(String message) {
    }

    public record TextAnswer(String answer) {
    }
}
