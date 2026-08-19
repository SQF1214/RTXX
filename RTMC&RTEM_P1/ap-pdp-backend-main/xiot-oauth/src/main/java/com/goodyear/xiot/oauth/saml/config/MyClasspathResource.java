package com.goodyear.xiot.oauth.saml.config;

import org.joda.time.DateTime;
import org.opensaml.util.resource.AbstractFilteredResource;
import org.opensaml.util.resource.ClasspathResource;
import org.opensaml.util.resource.ResourceException;
import org.opensaml.xml.util.DatatypeHelper;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;

public class MyClasspathResource extends AbstractFilteredResource {

    /** Classpath location of resource. */
    private ClassPathResource classPathResource;

    /** Last modification time, set to when resources is created. */
    private DateTime lastModTime;

    /**
     * Constructor.
     *
     * @param path the path to the file for this resource
     *
     * @throws ResourceException thrown if the resource path is null or empty or if the resource does not exist
     */
    public MyClasspathResource(String path) throws ResourceException {
        super();

        if (DatatypeHelper.isEmpty(path)) {
            throw new ResourceException("Resource path may not be null or empty");
        }
        classPathResource = new ClassPathResource(path);

        lastModTime = new DateTime();
    }


    /** {@inheritDoc} */
    public boolean exists() throws ResourceException {
        if (classPathResource != null) {
            return true;
        }

        return false;
    }

    /** {@inheritDoc} */
    public InputStream getInputStream() throws ResourceException {
        try {
            InputStream ins = classPathResource.getInputStream();
            return applyFilter(ins);
        } catch (IOException e) {
            throw new ResourceException("Unable to open resource: " + classPathResource);
        }
    }

    /** {@inheritDoc} */
    public DateTime getLastModifiedTime() throws ResourceException {
        return lastModTime;
    }

    /** {@inheritDoc} */
    public String getLocation() {
        return classPathResource.getPath();
    }

    /** {@inheritDoc} */
    public String toString() {
        return getLocation();
    }

    /** {@inheritDoc} */
    public int hashCode() {
        return getLocation().hashCode();
    }

    /** {@inheritDoc} */
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }

        if (o instanceof ClasspathResource) {
            return getLocation().equals(((ClasspathResource) o).getLocation());
        }

        return false;
    }
}