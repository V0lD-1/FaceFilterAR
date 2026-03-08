package com.app.facefitar.domain.usecase

import com.google.mlkit.vision.face.Face

class DetectFaceUseCase {
    operator fun invoke(faces: List<Face>): List<Face> {
        // Business logic for face detection can go here
        return faces
    }
}
