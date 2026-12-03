package example.sip;

import sipServlet.SIPServletInterface;
import sipServlet.SipServletRequestInterface;

/**
 * Servicio de desvio, asociado a erin en users.xml: todas las llamadas a erin
 * se desvian a carol.
 *
 * Como llamado, deja seguir la llamada hacia carol en lugar de hacia erin. El
 * proxy cambia la primera linea del INVITE (la Request-URI) pero no el To, asi
 * que carol recibe una llamada dirigida a erin, como en un desvio real. Al
 * desviar no se ejecuta el servlet de carol: cada llamada ejecuta como mucho un
 * servlet.
 *
 * Como llamante (erin llama a alguien sin servlet), no pone ninguna condicion:
 * deja seguir la llamada hacia el llamado.
 *
 * Solo usa el API de servlets, asi que funciona igual en el proxy de otro grupo.
 */
public class DesvioSIPServlet implements SIPServletInterface {
	/** Usuario al que pertenece este servlet. */
	private static final String USER = "sip:erin@SMA";
	/** Destino al que se desvian las llamadas a erin. */
	private static final String FORWARD_TO = "sip:carol@SMA";

	@Override
	public void doInvite(SipServletRequestInterface request) {
		String caller = request.getCallerURI();
		String callee = request.getCalleeURI();
		if (USER.equals(callee)) {
			System.out.println("[DesvioSIPServlet] " + caller + " -> " + callee + ": se desvia a " + FORWARD_TO);
			request.getProxy().proxyTo(FORWARD_TO);
		} else {
			System.out.println("[DesvioSIPServlet] " + caller + " -> " + callee + ": se deja seguir");
			request.getProxy().proxyTo(callee);
		}
	}
}
