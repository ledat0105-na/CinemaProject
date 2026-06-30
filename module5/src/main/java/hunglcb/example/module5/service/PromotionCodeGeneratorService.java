package hunglcb.example.module5.service;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Random;

@Service
public class PromotionCodeGeneratorService {
    
    private static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final Random random = new SecureRandom();

    public String generateCode(String prefix, String suffix, int middleLength, boolean useLetters, boolean useNumbers) {
        StringBuilder middle = new StringBuilder();
        String chars = "";
        
        if (useLetters && useNumbers) {
            chars = UPPERCASE + LOWERCASE + DIGITS;
        } else if (useLetters) {
            chars = UPPERCASE + LOWERCASE;
        } else if (useNumbers) {
            chars = DIGITS;
        } else {
            chars = UPPERCASE + DIGITS;
        }
        
        for (int i = 0; i < middleLength; i++) {
            middle.append(chars.charAt(random.nextInt(chars.length())));
        }
        
        return (prefix != null ? prefix : "") + middle.toString() + (suffix != null ? suffix : "");
    }

    public String generateCodeWithNumbers(String prefix, String suffix, int middleLength) {
        return generateCode(prefix, suffix, middleLength, false, true);
    }

    public String generateCodeWithLettersAndNumbers(String prefix, String suffix, int middleLength) {
        return generateCode(prefix, suffix, middleLength, true, true);
    }
}

