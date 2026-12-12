package pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto;

public enum TipoRecursoVisual {
    LOGOTIPO(2097152, 2048),
    LOGOTIPO_OSCURO(2097152, 2048),
    FAVICON(524288, 512);

    private final int maxBytes;
    private final int maxDimension;

    TipoRecursoVisual(int maxBytes, int maxDimension) {
        this.maxBytes = maxBytes;
        this.maxDimension = maxDimension;
    }

    public int maxBytes() { return maxBytes; }
    public int maxDimension() { return maxDimension; }
}
