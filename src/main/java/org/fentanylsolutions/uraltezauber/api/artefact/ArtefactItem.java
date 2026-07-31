package org.fentanylsolutions.uraltezauber.api.artefact;

/**
 * Public contract for items recognised by Uralte Zauber's artefact lookup.
 */
public interface ArtefactItem {

    ArtefactType getArtefactType();

    boolean isArtefactEnabled();
}
