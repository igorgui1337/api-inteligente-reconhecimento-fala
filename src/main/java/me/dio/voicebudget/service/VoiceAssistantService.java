package me.dio.voicebudget.service;

import me.dio.voicebudget.tools.TransactionTools;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * Fluxo principal do desafio:
 * áudio -> transcrição (Speech-to-Text) -> ChatClient interpreta a intenção
 * e chama as ferramentas reais (Tool Calling) -> resposta em texto e,
 * quando pedido, convertida de volta em áudio (Text-to-Speech).
 */
@Service
public class VoiceAssistantService {

    private final ChatClient chatClient;
    private final TranscriptionModel transcriptionModel;
    private final TextToSpeechModel textToSpeechModel;
    private final TransactionTools transactionTools;

    public VoiceAssistantService(ChatClient.Builder chatClientBuilder,
                                 TranscriptionModel transcriptionModel,
                                 TextToSpeechModel textToSpeechModel,
                                 TransactionTools transactionTools) {
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                        Você é um assistente financeiro pessoal em português brasileiro.
                        Use as ferramentas disponíveis para registrar e consultar transações
                        sempre que o usuário pedir. Nunca invente valores: se faltar o valor
                        ou a descrição, pergunte. Responda de forma curta e clara, confirmando
                        o que foi feito com os valores em reais.
                        """)
                .build();
        this.transcriptionModel = transcriptionModel;
        this.textToSpeechModel = textToSpeechModel;
        this.transactionTools = transactionTools;
    }

    public String transcribe(Resource audio) {
        return transcriptionModel.transcribe(audio);
    }

    public String answer(String command) {
        return chatClient.prompt()
                .user(command)
                .tools(transactionTools)
                .call()
                .content();
    }

    public VoiceAnswer answerVoice(Resource audio) {
        String transcript = transcribe(audio);
        String answer = answer(transcript);
        return new VoiceAnswer(transcript, answer);
    }

    public byte[] speak(String text) {
        return textToSpeechModel.call(text);
    }

    public record VoiceAnswer(String transcript, String answer) {
    }
}
