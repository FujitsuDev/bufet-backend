# Изображения продуктов в MinIO

Перед запуском приложения создайте бакет из `MINIO_BUCKET` (по умолчанию `product-images`). Учётной записи бэкенда нужны права `s3:PutObject` и `s3:DeleteObject` для `products/*`, а также `s3:GetBucketLocation` для бакета.

Передайте приложению переменные окружения.

| Переменная | Назначение |
| --- | --- |
| `MINIO_ENDPOINT` | Адрес для бэкенда. По умолчанию `http://localhost:9000`. Хост и порт также можно задать через `MINIO_HOST` и `MINIO_PORT`. |
| `MINIO_PUBLIC_URL` | Базовый адрес без имени бакета, доступный покупателям и продавцам. По умолчанию совпадает с `MINIO_ENDPOINT`. |
| `MINIO_BUCKET` | Имя бакета. По умолчанию `product-images`. |
| `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY` | Ключи бэкенда. Если они отсутствуют, используются `MINIO_ROOT_USER` и `MINIO_ROOT_PASSWORD`. |

Разрешите чтение по прямой ссылке через политику бакета или шлюз на `MINIO_PUBLIC_URL`. Для прямых ссылок MinIO можно применить следующую политику анонимного доступа к префиксу `products/`. Замените `product-images` на имя своего бакета.

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": {"AWS": ["*"]},
      "Action": ["s3:GetObject"],
      "Resource": ["arn:aws:s3:::product-images/products/*"]
    }
  ]
}
```

Для `MINIO_PUBLIC_URL=http://192.168.1.42:9000` приложение сохраняет ссылки вида `http://192.168.1.42:9000/product-images/products/<uuid>.jpg`.
