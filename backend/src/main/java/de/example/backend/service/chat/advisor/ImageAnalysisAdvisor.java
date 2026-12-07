package de.example.backend.service.chat.advisor;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;

import de.example.backend.service.chat.image_analysis.ImageAnalysisResult;

/**
 * Appends the analysis of the images sent with the message to the user message.
 * Mate and the chat memory only see this text, never the images.
 */
public class ImageAnalysisAdvisor implements BaseAdvisor {

    public static final String IMAGE_ANALYSES = "image-analyses";

    private int order = 0;

    public ImageAnalysisAdvisor setOrder(int order) {
        this.order = order;
        return this;
    }

    @Override
    public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
        List<ImageAnalysisResult> analyses = getAnalyses(request);
        if (analyses.isEmpty())
            return request;

        String userText = request.prompt().getUserMessage().getText();
        String augmentedUserText = userText + "\n\n" + describe(analyses);

        return request.mutate()
                .prompt(request.prompt().augmentUserMessage(augmentedUserText))
                .build();
    }

    @Override
    public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
        return chatClientResponse;
    }

    @Override
    public int getOrder() {
        return this.order;
    }

    public static String describe(List<ImageAnalysisResult> analyses) {
        return IntStream.range(0, analyses.size())
                .mapToObj(index -> describe(index + 1, analyses.get(index)))
                .collect(Collectors.joining("\n"));
    }

    private static String describe(int imageNumber, ImageAnalysisResult analysis) {
        StringBuilder text = new StringBuilder()
                .append("<image_analysis image=\"%d\" contains_recipe=\"%b\">\n"
                        .formatted(imageNumber, analysis.isContainsRecipe()))
                .append(escape(analysis.getDescription().strip()))
                .append('\n');

        if (!analysis.getSubImages().isEmpty()) {
            text.append("<sub_images>\n");
            analysis.getSubImages().forEach(subImage -> text
                    .append("<sub_image key=\"%s\">%s</sub_image>\n"
                            .formatted(subImage.getKey(), escape(subImage.getDescription()))));
            text.append("</sub_images>\n");
        }
        return text.append("</image_analysis>").toString();
    }

    /**
     * The texts come from the image, so they must not be able to close or forge tags.
     */
    private static String escape(String text) {
        if (text == null)
            return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    @SuppressWarnings("unchecked")
    private static List<ImageAnalysisResult> getAnalyses(ChatClientRequest request) {
        Object obj = request.context().get(IMAGE_ANALYSES);
        if (obj instanceof List<?> analyses)
            return (List<ImageAnalysisResult>) analyses;
        return List.of();
    }
}
