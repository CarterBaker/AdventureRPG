package editor.bootstrap.propertiespipeline.properties;

public interface PropertyRowProvider extends PropertiesProvider {

    /*
     * A window whose value rows come from one of its systems or managers, handed over whole instead of forwarded.
     */

    PropertyRowSource getPropertyRows();
}
