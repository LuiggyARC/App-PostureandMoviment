# App Posture and Moviment

Aplicativo Android experimental para análise postural em tempo real utilizando visão computacional e Machine Learning.

O projeto combina **CameraX**, **Google ML Kit Pose Detection** e um classificador treinado em Python, exportado para **ONNX**, para transformar landmarks corporais em métricas geométricas e classificações de padrões posturais.

> **Aviso:** este projeto é educacional e experimental. Ele não realiza diagnóstico médico e não deve ser utilizado como substituto de avaliação profissional.

## Objetivo

O aplicativo captura a imagem da câmera do celular, identifica landmarks corporais e calcula métricas posturais em tempo real, incluindo:

- inclinação dos ombros;
- inclinação do quadril;
- inclinação/eixo do tronco;
- inclinação da cabeça.

As métricas são suavizadas temporalmente, consolidadas durante uma janela de medição e utilizadas como entrada para um modelo de Machine Learning executado localmente no Android.

## Pipeline

```text
CameraX
   ↓
ML Kit Pose Detection
   ↓
33 landmarks corporais
   ↓
PostureFeatureExtractor
   ↓
shoulderAngle
hipAngle
trunkAngle
headTilt
   ↓
MetricSmoother
   ↓
PostureMeasurement
   ↓
PostureSample
   ↓
Extra Trees / ONNX Runtime
   ↓
Classificação experimental
```

## Tecnologias

### Android

- Kotlin
- Android Studio
- CameraX
- Google ML Kit Pose Detection
- ONNX Runtime Android

### Machine Learning

- Python
- pandas
- scikit-learn
- ExtraTreesClassifier
- ONNX
- skl2onnx

## Modelo de Machine Learning

O modelo experimental utiliza quatro features, nesta ordem:

```text
1. shoulderAngle
2. hipAngle
3. trunkAngle
4. headTilt
```

A ordem das features precisa ser preservada durante o treinamento e também durante a inferência no Android.

O classificador escolhido foi:

```python
ExtraTreesClassifier(
    n_estimators=200,
    max_depth=None,
    min_samples_leaf=1,
    random_state=42
)
```

### Avaliação experimental

Em um conjunto de teste estratificado com 80 amostras:

| Métrica | Resultado |
|---|---:|
| Accuracy | 92,5% |
| Precision | 92,5% |
| Recall | 92,5% |
| F1-score | 92,5% |
| ROC-AUC | 98,81% |

Matriz de confusão:

```text
                 Previsto
              Classe 0  Classe 1

Classe 0          37        3
Classe 1           3       37
```

Esses resultados correspondem ao **dataset sintético utilizado na prova de conceito** e não representam desempenho clínico.

## Estrutura principal

```text
app/src/main/
├── assets/
│   └── posture_model.onnx
├── java/com/example/postureanalyzer/
│   ├── MainActivity.kt
│   ├── PoseAnalyzer.kt
│   ├── PoseOverlayView.kt
│   ├── PostureFeatureExtractor.kt
│   ├── MetricSmoother.kt
│   ├── PostureMeasurement.kt
│   ├── PostureSample.kt
│   ├── PostureDatasetManager.kt
│   └── PostureClassifier.kt
├── res/
└── AndroidManifest.xml
```

## Fluxo de coleta

1. A pessoa entra no enquadramento.
2. O app verifica se o corpo está sendo detectado.
3. O usuário inicia a medição.
4. O aplicativo realiza uma contagem regressiva.
5. Vários frames válidos são coletados.
6. As métricas são suavizadas e consolidadas.
7. Uma `PostureSample` é criada.
8. As amostras podem ser exportadas para CSV.

## Treinamento em Python

```text
CSV
↓
pandas
↓
scikit-learn
↓
Extra Trees
↓
avaliação
↓
modelo final
↓
skl2onnx
↓
posture_model.onnx
```

Exemplo de conversão para ONNX:

```python
import joblib
from skl2onnx import convert_sklearn
from skl2onnx.common.data_types import FloatTensorType

model = joblib.load("posture_extra_trees_final.joblib")

initial_type = [
    ("input", FloatTensorType([None, 4]))
]

onnx_model = convert_sklearn(
    model,
    initial_types=initial_type,
    target_opset=17
)

with open("posture_model.onnx", "wb") as file:
    file.write(onnx_model.SerializeToString())
```

## Limitações atuais

- O conjunto de treinamento utilizado na prova de conceito é sintético.
- O projeto ainda não possui validação clínica.
- A saída do modelo deve ser interpretada como classificação experimental de padrão postural.
- Pose estimation 2D não equivale a exame clínico nem a reconstrução tridimensional da coluna.
- Câmera, distância, enquadramento e iluminação podem afetar as medições.

## Próximos passos

- ampliar o dataset;
- coletar dados de diferentes participantes;
- separar treino e teste por participante;
- investigar datasets acadêmicos de pose e escoliose;
- melhorar a calibração e estabilidade das medições;
- avaliar modelos temporais com sequências de pose;
- melhorar a apresentação das probabilidades e incerteza do modelo.

## Status

Projeto em desenvolvimento para estudo de:

- visão computacional;
- pose estimation;
- feature engineering;
- classificação supervisionada;
- avaliação de modelos;
- deployment de Machine Learning no Android.

## Licença

Defina uma licença antes de reutilizar ou distribuir o projeto publicamente. Dependências, modelos e datasets externos podem possuir termos de uso próprios.
