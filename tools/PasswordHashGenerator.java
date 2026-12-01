import com.campus.trade.util.PasswordUtil;

/**
 * 密码摘要生成器（用于生成 SQL 种子数据中的 password_hash）。
 *
 * <pre>
 * javac -cp target/classes -d tools/classes tools/PasswordHashGenerator.java
 * java -cp "target/classes;tools/classes" PasswordHashGenerator "Admin@123456" "123456"
 * </pre>
 */
public class PasswordHashGenerator {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("用法: java PasswordHashGenerator <明文密码> [更多密码...]");
            return;
        }
        for (String password : args) {
            System.out.println(password + "\t" + PasswordUtil.hash(password));
        }
    }
}
