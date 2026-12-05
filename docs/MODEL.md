# Model card

| | |
|---|---|
| Architecture | YOLOv8n-cls (CNN), transfer learning from ImageNet weights |
| Format | ONNX (`best.onnx`, ~5.5 MB), run on device with ONNX Runtime (Android + Desktop) |
| Input | 224×224 RGB, values 0–1, NCHW; shortest side resized to 224, then center crop |
| Output | 6 probabilities (softmax): `dano_insectos`, `mancha_gris`, `no_hoja`, `roya_comun`, `sana`, `tizon_foliar` |
| Training data | 12,139 images: Kaggle *Corn or Maize Leaf Disease* (smaranjitghose), Mendeley corn leaf dataset (hmkd6nbngr), and COCO128 / Imagenette images as the `no_hoja` (not a leaf) class; exact duplicates removed by MD5 |
| Validation accuracy | 99.2 % (top-1) |

## Limitations (read before trusting the numbers)

1. **The 99.2 % is optimistic.** The Mendeley images for rust, blight and gray leaf spot are published together with augmented copies (`_aug1`, `_aug2`, `_aug3`, `_enhanced`). Copies of the same leaf can end up in both training and validation, so validation partly measures memory. A split by original leaf (group split) would give a more honest number; it is planned, not done.
2. **Closed-set classifier.** The model must choose one of its 6 classes for any image, even things it never saw. In testing, a photo of a dog came out as leaf blight (~90 %) and a floor as healthy (~88 %).
3. **Softmax scores are over-confident.** A 90 % score is the model's preference among 6 options, not a calibrated probability of being right.
4. **Studio-like training images.** Most training photos are single leaves on plain backgrounds. Field photos with soil, several leaves or strong shadows are harder.

## Mitigations in the app

- **Plant color check** (`PlantColorCheck`, `commonMain`): before trusting the model, the app measures the share of plant-colored pixels (green to yellow-green) in the model input. Below 15 % the result is "not a corn leaf" and the model scores are hidden. The bundled leaf samples measure 56–97 %. It rejects dogs, floors, faces and most objects; it does not reject green things that are not corn (grass, other plants).
- **Uncertainty rule:** below 60 % confidence the result is shown as "Uncertain" and the farmer is asked to retake the photo.
- **Explainability:** the occlusion heatmap shows which part of the leaf drove the diagnosis, so the user can see when the model looks at the background instead of the lesion.
- **No doses:** treatment text is general guidance from cited extension sources (see `KNOWLEDGE_SOURCES.md`); product and dose decisions are left to an agronomist.

## Next steps

- Group-split retraining to get an honest accuracy figure.
- More negative images (soil, hands, pets, grass, other crops) taken with phones in the field.
- Field photos from Cañete farms, labeled by an agronomist.
