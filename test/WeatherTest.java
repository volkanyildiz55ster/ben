import com.volkanyildiz.asistan.Weather;
public class WeatherTest {
    public static void main(String[] a) throws Exception {
        String json = "{'current':{'time':'2026-12-31T17:30','temperature_2m':4.4,'apparent_temperature':1.2,'relative_humidity_2m':80,"
            + "'weather_code':61,'wind_speed_10m':12,'wind_direction_10m':90,'is_day':0},"
            + "'hourly':{'time':['2026-12-31T17:00','2026-12-31T18:00'],'temperature_2m':[4,3],'weather_code':[61,3],'precipitation_probability':[70,null]},"
            + "'daily':{'time':['2026-12-31','2027-01-01'],'weather_code':[61,71],'temperature_2m_max':[6,2],'temperature_2m_min':[1,-3],"
            + "'precipitation_probability_max':[80,60],'sunrise':['2026-12-31T08:25','2027-01-01T08:25'],'sunset':['2026-12-31T17:45','2027-01-01T17:46'],'uv_index_max':[1.2,1]}}";
        Weather w = Weather.parse(json.replace('\'', '"'), "Ankara");
        if (!w.summary(0).contains("4 derece, yağmurlu") || !w.summary(0).contains("Şemsiye")) throw new AssertionError(w.summary(0));
        if (!w.summary(2).contains("kar yağışlı") || !w.summary(1).contains("yüzde 70")) throw new AssertionError(w.summary(2));
        if (!w.sunset.equals("17:45") || w.hRain[1] != 0) throw new AssertionError("alanlar");
        for (int c : new int[]{0, 3, 45, 55, 75, 82, 86, 99}) Weather.describe(c);
        if (!Weather.forecastUrl(39.9, 32.8).contains("latitude=39.900&longitude=32.800")) throw new AssertionError("url");
        System.out.println("hava testleri geçti");
    }
}
