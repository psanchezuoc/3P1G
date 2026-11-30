package grupofp.modelo;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Superior")
public class HabitacionSuperior extends Habitacion {
    public HabitacionSuperior() {}

    public HabitacionSuperior(String numero, int capacidad, double precioNoche, boolean tieneBalcon) {
        super(numero, capacidad, precioNoche);
        setTieneBalcon(tieneBalcon);
    }

    public boolean isTieneBalcon() {
        String detalle = getDetalleExtra();
        return "Con balcón".equalsIgnoreCase(detalle) || Boolean.parseBoolean(detalle);
    }

    public void setTieneBalcon(boolean tieneBalcon) {
        setDetalleExtra(tieneBalcon ? "Con balcón" : "Sin balcón");
    }

    @Override
    public String getCategoria() {
        return "Superior";
    }
}
