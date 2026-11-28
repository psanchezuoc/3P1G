package grupofp.modelo;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("Suite")
public class Suite extends Habitacion {
    private boolean tieneJacuzzi;

    public Suite() {}

    public Suite(String numero, int capacidad, double precioNoche, boolean tieneJacuzzi) {
        super(numero, capacidad, precioNoche);
        this.tieneJacuzzi = tieneJacuzzi;
    }

    public boolean isTieneJacuzzi() { return tieneJacuzzi; }
    public void setTieneJacuzzi(boolean tieneJacuzzi) { this.tieneJacuzzi = tieneJacuzzi; }

    @Override
    public String getCategoria() {
        return "Suite";
    }
}
