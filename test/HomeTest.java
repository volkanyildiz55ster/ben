import com.volkanyildiz.asistan.HomeApi;
import java.util.List;

public class HomeTest {
    static final List<HomeApi.Device> D = HomeApi.devices("Salon ışığı = light.salon\nPriz=switch.priz\nKapı kilidi = lock.kapi\n"
            + "Mutfak lambası = light.mutfak\nGaraj = cover.garaj\nbozuk satır\nKötü = light.x\"}");

    static void eq(String in, String service, String entity, boolean security) {
        HomeApi.Command c = HomeApi.match(in, D);
        if (c == null || !(c.domain + "/" + c.service).equals(service) || !c.device.entity.equals(entity) || c.security != security)
            throw new AssertionError(in + " -> " + (c == null ? "null" : c.domain + "/" + c.service + " " + c.device.entity + " " + c.security));
    }

    static void none(String in) {
        if (HomeApi.match(in, D) != null) throw new AssertionError("eşleşmemeli: " + in);
    }

    public static void main(String[] args) {
        if (D.size() != 5) throw new AssertionError("liste " + D.size());
        eq("Salon ışığını aç", "homeassistant/turn_on", "light.salon", false);
        eq("salon ışığı kapat", "homeassistant/turn_off", "light.salon", false);
        eq("Prizi kapat", "homeassistant/turn_off", "switch.priz", false);
        eq("mutfak lambasını söndür", "homeassistant/turn_off", "light.mutfak", false);
        eq("kapı kilidini aç", "lock/unlock", "lock.kapi", true);
        eq("kapı kilidini kapat", "lock/lock", "lock.kapi", true);
        eq("garajı aç", "cover/open_cover", "cover.garaj", true);
        none("feneri aç");
        none("prizi kilitle");
        none("ışığı aç");
        none("youtube aç");
        none("prizma aç");
        none("salon ışığı nasıl açılır");
        if (!HomeApi.confirmed("Onaylıyorum") || !HomeApi.confirmed("evet") || HomeApi.confirmed("onaylamıyorum") || HomeApi.confirmed("hayır"))
            throw new AssertionError("onay");
        if (!"http://192.168.1.20:8123".equals(HomeApi.base("http://192.168.1.20:8123/")) || HomeApi.base("https://ev.example.com") == null
                || HomeApi.base("http://homeassistant.local:8123") == null) throw new AssertionError("adres");
        for (String bad : new String[]{"http://ev.example.com", "http://10.0.0.1.example.com", "http://172.32.0.1", "ftp://192.168.1.1",
                "http://192.168.1.2@example.com", "192.168.1.2", ""})
            if (HomeApi.base(bad) != null) throw new AssertionError("reddedilmeli: " + bad);
        System.out.println("akıllı ev testleri geçti");
    }
}
