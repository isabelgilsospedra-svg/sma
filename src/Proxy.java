import java.net.BindException;

import proxy.ProxyUserLayer;

/**
 * Punto de entrada del Proxy.
 *
 * Sin argumentos usa el puerto SIP estandar (5060) con loose routing y debug
 * activados. Con argumentos tienen que ir los tres: puerto, loose routing y debug.
 *
 * Un argumento incorrecto no debe acabar en una excepcion: se dice cual esta mal
 * y por que, se muestra el uso y el Proxy termina con codigo 1.
 */
public class Proxy {
	private static final String USAGE = "Uso: java Proxy [puertoescuchaProxy loose-routing(true/false) debug(true/false)]";

	public static void main(String[] args) throws Exception {
		int listenPort = 5060;
		boolean looseRouting = true;
		boolean debug = true;

		if (args.length == 3) {
			listenPort = parsePort(args[0]);
			looseRouting = parseBoolean(args[1], "loose-routing");
			debug = parseBoolean(args[2], "debug");
		} else if (args.length != 0) {
			fail("El Proxy recibe tres argumentos o ninguno (recibidos: " + args.length + ")");
		}

		System.out.println("Proxy: puerto " + listenPort + ", loose-routing " + looseRouting + ", debug " + debug);
		ProxyUserLayer userLayer = null;
		try {
			userLayer = new ProxyUserLayer(listenPort, looseRouting, debug);
		} catch (BindException e) {
			// El puerto es valido pero ya lo usa otro programa, normalmente otro Proxy abierto.
			fail("El puerto " + listenPort + " ya esta en uso: cierra el otro Proxy o elige otro puerto");
		}
		// El proxy no lee el teclado: el hilo principal se queda escuchando la red.
		userLayer.startListening();
	}

	/** Convierte "true" o "false" en booleano. Cualquier otro valor es un error de uso y el Proxy termina. */
	private static boolean parseBoolean(String value, String name) {
		if (value.equalsIgnoreCase("true")) {
			return true;
		}
		if (value.equalsIgnoreCase("false")) {
			return false;
		}
		fail("El parametro " + name + " solo puede ser true o false (recibido: " + value + ")");
		return false; // no se llega aqui: fail() termina el programa
	}

	/** Lee el puerto de escucha: un numero entre 1 y 65535. Si no lo es, el Proxy termina. */
	private static int parsePort(String value) {
		try {
			int port = Integer.parseInt(value);
			if (port >= 1 && port <= 65535) {
				return port;
			}
		} catch (NumberFormatException e) {
			// se trata igual que un numero fuera de rango
		}
		fail("El parametro puertoescuchaProxy debe ser un numero entre 1 y 65535 (recibido: " + value + ")");
		return 0; // no se llega aqui
	}

	/** Error de uso: explica que esta mal, muestra el uso correcto y termina con codigo 1. */
	private static void fail(String message) {
		System.err.println(message);
		System.err.println(USAGE);
		System.exit(1);
	}
}
