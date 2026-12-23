package turnoexpress;

import java.time.LocalDateTime;

public class TurnoTest {
    static final LocalDateTime BASE = LocalDateTime.of(2027, 1, 5, 10, 0);
    static Turno turno(long negocio, long empleado, int desde, int hasta) {
        return new Turno(negocio, empleado, BASE.plusMinutes(desde), BASE.plusMinutes(hasta));
    }
    static void comprobar(String caso, boolean esperado, Turno otro) {
        Turno cita = turno(1, 1, 0, 30);
        if (cita.entraEnConflictoCon(otro) != esperado ||
            otro.entraEnConflictoCon(cita) != esperado) throw new AssertionError(caso);
        System.out.println("OK " + caso);
    }
    public static void main(String[] args) {
        comprobar("duplicado", true, turno(1,1,0,30));
        comprobar("cruce parcial", true, turno(1,1,15,45));
        comprobar("intervalo contenido", true, turno(1,1,5,20));
        comprobar("citas consecutivas", false, turno(1,1,30,60));
        comprobar("otro empleado", false, turno(1,2,0,30));
        comprobar("otro negocio", false, turno(2,1,0,30));
        for (int fin : new int[]{0,-1}) {
            try {
                turno(1,1,0,fin);
                throw new AssertionError("Se aceptó una duración inválida");
            } catch (IllegalArgumentException esperado) {
                System.out.println("OK duracion " + fin);
            }
        }
    }
}
