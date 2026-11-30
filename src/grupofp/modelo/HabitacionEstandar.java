package grupofp.modelo;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Estándar")
public class HabitacionEstandar extends Habitacion {
    public HabitacionEstandar() {}

    public HabitacionEstandar(String numero, int capacidad, double precioNoche, String tipoCama) {
        super(numero, capacidad, precioNoche);
        setTipoCama(tipoCama);
    }

    public String getTipoCama() { return getDetalleExtra(); }
    public void setTipoCama(String tipoCama) { setDetalleExtra(tipoCama); }

    @Override
    public String getCategoria() {
        return "Estándar";
    }
}
