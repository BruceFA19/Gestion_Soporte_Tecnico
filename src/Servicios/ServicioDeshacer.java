package Servicios;

import Estructuras.ListaEnlazada;
import Estructuras.Pila;
import modelo.Enums.EstadoTicket;
import modelo.Enums.TipoAccion;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import modelo.Users.Usuario;
import java.time.LocalDateTime;

public class ServicioDeshacer {

    private final AlmacenDatos almacen;

    public ServicioDeshacer(AlmacenDatos almacen) {
        if (almacen == null) {
            throw new IllegalArgumentException("El servicio necesita el almacén de datos");
        }
        this.almacen = almacen;
    }

    void registrar(String idUsuario, RegistroDeshacer registro) {
        almacen.historialDe(idUsuario).apilar(registro);
    }

    public boolean puedeDeshacer(String idUsuario) {
        return !almacen.historialDe(idUsuario).estaVacia();
    }

    public int contarDeshacibles(String idUsuario) {
        return almacen.historialDe(idUsuario).getTamanio();
    }

    public String describirUltima(String idUsuario) {
        RegistroDeshacer ultimo = almacen.historialDe(idUsuario).obtenerCima();
        return (ultimo == null) ? null : ultimo.getDescripcion();
    }

    public ListaEnlazada<RegistroDeshacer> listar(String idUsuario) {
        return almacen.historialDe(idUsuario).toListaEnlazada();
    }

    public void limpiar(String idUsuario) {
        almacen.historialDe(idUsuario).vaciar();
    }

    public Ticket deshacerUltima(String idUsuario) {
        Pila<RegistroDeshacer> pila = almacen.historialDe(idUsuario);
        RegistroDeshacer registro = pila.desapilar();
        if (registro == null) {
            throw new IllegalStateException("No hay acciones para deshacer");
        }
        Ticket ticket = almacen.buscarTicket(registro.getCodigoTicket());
        if (ticket == null) {
            throw new IllegalStateException("No se puede deshacer \"" + registro.getDescripcion() + "\": el ticket ya no existe");
        }
        LocalDateTime ahora = almacen.ahora();
        try {
            revertir(registro, ticket, ahora);
        } catch (IllegalStateException e) {
            throw new IllegalStateException("No se puede deshacer \"" + registro.getDescripcion() + "\" (se descartó del historial): "
                    + e.getMessage(), e);
        }
        almacen.registrar(TipoAccion.DESHACER, ticket.getCodigoTicket(), idUsuario, "Se deshizo: " + registro.getDescripcion());
        return ticket;
    }

    private void revertir(RegistroDeshacer registro, Ticket ticket, LocalDateTime ahora) {
        Asignatario tecnico = tecnico(registro.getIdTecnico());
        switch (registro.getTipo()) {
            case INICIO_ATENCION:
                exigir(ticket, EstadoTicket.EN_PROGRESO, tecnico);
                tecnico.liberarTicket(ticket, ahora);
                tecnico.recibirTicket(ticket, ahora);
                break;
            case ESPERA_USUARIO:
                exigir(ticket, EstadoTicket.EN_ESPERA_USUARIO, tecnico);
                tecnico.reanudar(ticket, ahora);
                break;
            case REANUDACION:
                exigir(ticket, EstadoTicket.EN_PROGRESO, tecnico);
                tecnico.ponerEnEspera(ticket, ahora);
                break;
            case RESOLUCION:
                exigir(ticket, EstadoTicket.RESUELTO, tecnico);
                tecnico.reabrirTicket(ticket, ahora);
                almacen.indexarVencimiento(ticket);
                break;
            case REASIGNACION:
                exigir(ticket, EstadoTicket.ASIGNADO, tecnico);
                Asignatario anterior = tecnico(registro.getIdTecnicoAnterior());
                tecnico.liberarTicket(ticket, ahora);
                anterior.recibirTicket(ticket, ahora);
                break;
            default:
                throw new IllegalStateException("tipo de acción desconocido");
        }
    }

    private Asignatario tecnico(String idTecnico) {
        Usuario usuario = almacen.buscarUsuario(idTecnico);
        if (!(usuario instanceof Asignatario)) {
            throw new IllegalStateException("el técnico " + idTecnico + " ya no está registrado");
        }
        return (Asignatario) usuario;
    }

    private static void exigir(Ticket ticket, EstadoTicket estadoEsperado, Asignatario tecnico) {
        if (ticket.getEstado() != estadoEsperado) {
            throw new IllegalStateException("el ticket cambió de estado y ahora está \"" + ticket.getEstado().getEtiqueta() + "\"");
        }
        if (ticket.getAsignatario() != tecnico) {
            throw new IllegalStateException("el ticket ya no está a cargo de " + tecnico.getNombreCompleto());
        }
    }

}
