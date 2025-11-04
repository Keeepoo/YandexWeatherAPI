import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class WeatherServiceSimple {
    private static final String API_URL = "https://api.weather.yandex.ru/v2/forecast";
    private static final String API_KEY = "6d42b80c-d4ff-4c64-9d49-3d011fcece96";

    public static void main(String[] args) {
        try {
            double lat = 59.57;
            double lon = 30.19;
            int limit = 7;

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            String url = String.format("%s?lat=%.5f&lon=%.5f&limit=%d",
                            API_URL, lat, lon, limit)
                    .replace(",", ".");

            System.out.println("URL: " + url);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("X-Yandex-Weather-Key", API_KEY)
                    .GET()
                    .build();

            System.out.println("Отправляем запрос к Яндекс Погоде...");
            System.out.println("Заголовок X-Yandex-Weather-Key: " + API_KEY);

            // Отправляем запрос
            HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString()
            );

            // Проверяем статус
            if (response.statusCode() == 200) {
                String jsonResponse = response.body();

                // 1. Выводим весь JSON-ответ
                System.out.println("ПОЛНЫЙ ОТВЕТ ОТ СЕРВИСА:");
                System.out.println(jsonResponse);
                System.out.println("=" .repeat(50));

                // 2. Простой парсинг JSON без библиотек - ищем температуру в fact
                String factSection = "\"fact\":";
                int factIndex = jsonResponse.indexOf(factSection);
                if (factIndex != -1) {
                    String tempLabel = "\"temp\":";
                    int tempIndex = jsonResponse.indexOf(tempLabel, factIndex);
                    if (tempIndex != -1) {
                        int start = tempIndex + tempLabel.length();
                        int end = jsonResponse.indexOf(",", start);
                        if (end == -1) end = jsonResponse.indexOf("}", start);

                        String tempStr = jsonResponse.substring(start, end).trim();
                        System.out.println("ТЕКУЩАЯ ТЕМПЕРАТУРА: " + tempStr + "°C");
                    }
                }

                // 3. Считаем среднюю температуру по дням
                String tempAvgLabel = "\"temp_avg\":";
                int count = 0;
                double sum = 0;
                int index = 0;

                System.out.println("\nСРЕДНИЕ ТЕМПЕРАТУРЫ ПО ДНЯМ:");
                while ((index = jsonResponse.indexOf(tempAvgLabel, index)) != -1) {
                    int start = index + tempAvgLabel.length();
                    int end = jsonResponse.indexOf(",", start);
                    if (end == -1) end = jsonResponse.indexOf("}", start);

                    String tempStr = jsonResponse.substring(start, end).trim();
                    try {
                        int temp = Integer.parseInt(tempStr);
                        System.out.println("День " + (count + 1) + ": " + temp + "°C");
                        sum += temp;
                        count++;
                    } catch (NumberFormatException e) {
                        // Пропускаем некорректные значения
                    }
                    index = end;
                }

                if (count > 0) {
                    double average = sum / count;
                    System.out.printf("СРЕДНЯЯ ТЕМПЕРАТУРА ЗА %d ДНЕЙ: %.1f°C\n", count, average);
                } else {
                    System.out.println("Не найдены данные о средней температуре по дням");
                }

            } else {
                System.out.println("ОШИБКА: HTTP статус " + response.statusCode());
                System.out.println("Тело ответа: " + response.body());
            }

        } catch (Exception e) {
            System.err.println("Произошла ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }
}