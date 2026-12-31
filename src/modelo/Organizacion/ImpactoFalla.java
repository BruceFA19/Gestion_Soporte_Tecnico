package modelo.Organizacion;

import Estructuras.ListaEnlazada;

public class ImpactoFalla {

	 public static final int ALCANCE_PUNTUAL = 1;
	    public static final int ALCANCE_MEDIO = 2;
	    public static final int ALCANCE_AMPLIO = 3;

	    private final Equipo equipoOrigen;
	    private final ListaEnlazada<Equipo> afectados;
	    private final ListaEnlazada<String> idsAgencias;
	    private final int alcance;

	    ImpactoFalla(Equipo equipoOrigen, ListaEnlazada<Equipo> afectados, ListaEnlazada<String> idsAgencias, int alcance) {
	        this.equipoOrigen = equipoOrigen;
	        this.afectados = afectados;
	        this.idsAgencias = idsAgencias;
	        this.alcance = alcance;
	    }

	    public Equipo getEquipoOrigen() {
	        return equipoOrigen;
	    }

	    public ListaEnlazada<Equipo> getAfectados() {
	        return afectados;
	    }

	    public int getCantidadAfectados() {
	        return afectados.getTamanio();
	    }

	    public ListaEnlazada<String> getIdsAgencias() {
	        return idsAgencias;
	    }

	    public int getCantidadAgencias() {
	        return idsAgencias.getTamanio();
	    }

	    public int getAlcance() {
	        return alcance;
	    }

	    public String getDescripcion() {
	        if (afectados.estaVacia()) {
	            return "Afecta solo a este equipo";
	        }
	        String equipos = (afectados.getTamanio() == 1) ? "1 equipo más" : afectados.getTamanio() + " equipos más";
	        String agencias = (idsAgencias.getTamanio() == 1) ? "1 agencia" : idsAgencias.getTamanio() + " agencias";
	        return "Afecta a " + equipos + " en " + agencias;
	    }
	
}
