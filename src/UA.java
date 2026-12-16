import java.net.BindException;
import java.net.InetAddress;
import java.net.UnknownHostException;

import ua.UaUserLayer;

/**
 * Punto de entrada del agente de usuario (UA).
 *
 * Comprueba los seis argumentos y crea la capa de usuario, que a su vez crea la
 * de transaccion y la de transporte. Despues reparte el trabajo en dos hilos:
 * uno escucha la red y el principal se queda leyendo comandos del teclado.
 *
 * Un argumento incorrecto no debe acabar en una excepcion: se dice cual esta mal
 * y por que, se muestra el uso y el UA termina con codigo 1.
 */
public class UA {
	private static final String USAGE = "Uso: java UA usuarioSIP puertoescuchaUA IPProxy puertoescuchaProxy debug(true/false) tiempo_registro";

	public static void main(String[] args) throws Exception {
		if (args.length != 6) {
			System.err.println(USAGE);
			System.exit(1);
		}
		System.out.println("UA launching with args: " + String.join(", ", args));

		String sipUser = args[0];
		// El usuario tiene que llevar dominio, por ejemplo alice@SMA. Es el mismo
		// formato que acepta SIPMessage al leer las cabeceras To y From: letras,
		// numeros y _, y el dominio puede llevar puntos.
		if (!sipUser.matches("\\w+@[\\w\\.]+")) {
			System.err.println("El usuario SIP debe tener formato nombre@dominio (por ejemplo alice@SMA); recibido: " + sipUser);
			System.err.println(USAGE);
			System.exit(1);
		}
		int listenPort = parsePort(args[1], "puertoescuchaUA");
		String proxyAddress = args[2];
		checkAddress(proxyAddress);
		int proxyPort = parsePort(args[3], "puertoescuchaProxy");
		boolean debug = parseBoolean(args[4]);
		int registerTime = parsePositiveInt(args[5], "tiempo_registro");

		UaUserLayer userLayer = null;
		try {
			userLayer = new UaUserLayer(sipUser, listenPort, proxyAddress, proxyPort, debug, registerTime);
		} catch (BindException e) {
			// El puerto es valido pero ya lo usa otro programa, normalmente otro UA abierto.
			fail("El puerto " + listenPort + " ya esta en uso: elige otro puertoescuchaUA");
		}

		// Hilo de red: recibe los mensajes SIP y se los pasa a la capa de transaccion.
		new Thread(userLayer::startListeningNetwork, "red-sip").start();

		// El primer REGISTER sale nada mas arrancar. Los comandos no se aceptan
		// hasta que llega su 200 OK.
		userLayer.register();

		// El hilo principal se queda leyendo el teclado.
		userLayer.startListeningKeyboard();
	}

	/** Convierte "true" o "false" en booleano. Cualquier otro valor es un error de uso y el UA termina. */
	private static boolean parseBoolean(String value) {
		if (value.equalsIgnoreCase("true")) {
			return true;
		}
		if (value.equalsIgnoreCase("false")) {
			return false;
		}
		fail("El parametro debug solo puede ser true o false (recibido: " + value + ")");
		return false; // no se llega aqui: fail() termina el programa
	}

	/** Lee un puerto UDP: un numero entre 1 y 65535. Si no lo es, el UA termina. */
	private static int parsePort(String value, String name) {
		try {
			int port = Integer.parseInt(value);
			if (port >= 1 && port <= 65535) {
				return port;
			}
		} catch (NumberFormatException e) {
			// se trata igual que un numero fuera de rango
		}
		fail("El parametro " + name + " debe ser un numero entre 1 y 65535 (recibido: " + value + ")");
		return 0; // no se llega aqui
	}

	/** Lee un numero entero mayor que 0, como el tiempo de registro en segundos. */
	private static int parsePositiveInt(String value, String name) {
		try {
			int number = Integer.parseInt(value);
			if (number > 0) {
				return number;
			}
		} catch (NumberFormatException e) {
			// se trata igual que un numero no positivo
		}
		fail("El parametro " + name + " debe ser un numero entero mayor que 0 (recibido: " + value + ")");
		return 0; // no se llega aqui
	}

	/**
	 * Comprueba que la direccion del proxy es una IP o un nombre que se puede
	 * resolver. Si no, el primer REGISTER fallaria al enviarse.
	 */
	private static void checkAddress(String address) {
		try {
			InetAddress.getByName(address);
		} catch (UnknownHostException e) {
			fail("El parametro IPProxy no es una direccion valida (recibido: " + address + ")");
		}
	}

	/** Error de uso: explica que esta mal, muestra el uso correcto y termina con codigo 1. */
	private static void fail(String message) {
		System.err.println(message);
		System.err.println(USAGE);
		System.exit(1);
	}
}
