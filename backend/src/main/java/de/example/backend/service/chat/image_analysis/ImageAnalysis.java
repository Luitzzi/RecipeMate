package de.example.backend.service.chat.image_analysis;

import de.example.backend.boundary.dto.chat.ai.ImageAnalysisAiDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ImageAnalysis {

    private int width;

    private int height;

    private ImageAnalysisAiDTO analysis;

}
