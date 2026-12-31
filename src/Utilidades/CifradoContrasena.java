package Utilidades;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

public class CifradoContrasena {

	public static final int ITERACIONES_POR_DEFECTO = 120000;

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final String PREFIJO = "pbkdf2";
    private static final int BYTES_SAL = 16;
    private static final int BITS_HASH = 256;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private CifradoContrasena() {
    }

    public static String cifrar(String contrasenaPlana) {
        return cifrar(contrasenaPlana, ITERACIONES_POR_DEFECTO);
    }

    public static String cifrar(String contrasenaPlana, int iteraciones) {
        if (contrasenaPlana == null || contrasenaPlana.isEmpty()) {
            throw new IllegalArgumentException("La contraseña no puede estar vacía");
        }
        if (iteraciones < 1) {
            throw new IllegalArgumentException("Las iteraciones deben ser al menos 1");
        }
        byte[] sal = new byte[BYTES_SAL];
        ALEATORIO.nextBytes(sal);
        byte[] hash = derivar(contrasenaPlana, sal, iteraciones);
        Base64.Encoder codificador = Base64.getEncoder();
        return PREFIJO + "$" + iteraciones + "$" + codificador.encodeToString(sal) + "$" + codificador.encodeToString(hash);
    }

    public static boolean verificar(String contrasenaPlana, String contrasenaCifrada) {
        if (contrasenaPlana == null || contrasenaCifrada == null) {
            return false;
        }
        String[] partes = contrasenaCifrada.split("\\$");
        if (partes.length != 4 || !partes[0].equals(PREFIJO)) {
            return false;
        }
        try {
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            if (iteraciones < 1) {
                return false;
            }
            byte[] calculado = derivar(contrasenaPlana, sal, iteraciones);
            return MessageDigest.isEqual(calculado, esperado);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivar(String contrasenaPlana, byte[] sal, int iteraciones) {
        PBEKeySpec especificacion = new PBEKeySpec(contrasenaPlana.toCharArray(), sal, iteraciones, BITS_HASH);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo cifrar la contraseña", e);
        } finally {
            especificacion.clearPassword();
        }
    }
	
}
