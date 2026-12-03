package example.sip;

import java.util.Calendar;

import sipServlet.SIPServletInterface;
import sipServlet.SipServletRequestInterface;

/**
 * Servlet de prueba del enunciado, asociado a dave en users.xml.
 *
 * Como llamado, dave solo recibe llamadas de boss y solo de 9:00 a 16:59. Como
 * llamante, el proxy solo ejecuta este servlet cuando el llamado no tiene
 * servlet propio, y entonces dave solo puede llamar de 10:00 a 10:59; si el
 * llamado tiene servlet, decide el suyo y este no se ejecuta. Las llamadas que
 * no cumplen se rechazan con 503.
 *
 * La hora es la del equipo donde corre el proxy. Para probar a cualquier hora
 * se puede fijar con la propiedad de Java sma.hora (por ejemplo -Dsma.hora=10
 * en los argumentos de la maquina virtual del proxy); sin ella se usa la hora
 * real. Solo usa el API de servlets y Java estandar, asi que funciona igual en
 * el proxy de otro grupo.
 */
public class HorarioSIPServlet implements SIPServletInterface {
	/** Usuario al que pertenece este servlet. */
	private static final String USER = "sip:dave@SMA";
	/** Unico llamante del que dave acepta llamadas. */
	private static final String BOSS = "sip:boss@SMA";

	@Override
	public void doInvite(SipServletRequestInterface request) {
		int hour = currentHour();
		String caller = request.getCallerURI();
		String callee = request.getCalleeURI();
		boolean allowed;
		String rule;
		if (USER.equals(callee)) {
			allowed = BOSS.equals(caller) && hour >= 9 && hour < 17;
			rule = "dave solo recibe llamadas de boss de 9 a 17";
		} else {
			allowed = hour >= 10 && hour < 11;
			rule = "dave solo llama de 10 a 11";
		}
		System.out.println("[HorarioSIPServlet] " + caller + " -> " + callee + " a las " + hour + " h: "
				+ (allowed ? "se deja seguir" : "se rechaza con 503 (" + rule + ")"));
		if (allowed) {
			request.getProxy().proxyTo(callee);
		} else {
			request.createResponse(503).send();
		}
	}

	/**
	 * Hora actual, de 0 a 23: la de la propiedad sma.hora si esta puesta y es un
	 * numero, y si no, la del reloj del equipo.
	 */
	private static int currentHour() {
		String fixed = System.getProperty("sma.hora");
		if (fixed != null) {
			try {
				return Integer.parseInt(fixed.trim());
			} catch (NumberFormatException e) {
				System.out.println("[HorarioSIPServlet] sma.hora no es un numero (" + fixed + "): se usa la hora real");
			}
		}
		return Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
	}
}
