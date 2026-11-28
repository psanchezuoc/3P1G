package grupofp.modelo;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Suite")
public class Suite extends Habitacion {
    public Suite() {}

    public Suite(String numero, int capacidad, double precioNoche, boolean tieneJacuzzi) {
        super(numero, capacidad, precioNoche);
        setTieneJacuzzi(tieneJacuzzi);
    }

    public boolean isTieneJacuzzi() {
        String detalle = getDetalleExtra();
        return "Con jacuzzi".equalsIgnoreCase(detalle) || Boolean.parseBoolean(detalle);
    }

    public void setTieneJacuzzi(boolean tieneJacuzzi) {
        setDetalleExtra(tieneJacuzzi ? "Con jacuzzi" : "Sin jacuzzi");
    }

    @Override
    public String getCategoria() {
        return "Suite";
    }
}
