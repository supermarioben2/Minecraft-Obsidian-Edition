const int FOG_SHAPE_SPHERICAL = 0;
const int FOG_SHAPE_CYLINDRICAL = 1;

vec4 _linearFog(vec4 fragColor, float fragDistance, vec4 fogColor, float fogStart, float fogEnd) {
#ifdef USE_FOG
    if (fragDistance <= fogStart) {
        return fragColor;
    }
    // Obsidian Edition: a straight line, as OpenGL's GL_LINEAR fog that 1.6.4 uses (Celeritas has smoothstep here).
    float factor = fragDistance < fogEnd ? (fragDistance - fogStart) / (fogEnd - fogStart) : 1.0; // alpha value of fog is used as a weight
    vec3 blended = mix(fragColor.rgb, fogColor.rgb, factor * fogColor.a);

    return vec4(blended, fragColor.a); // alpha value of fragment cannot be modified
#else
    return fragColor;
#endif
}

float _linearFogValue(float fragDistance, float fogStart, float fogEnd) {
#ifdef USE_FOG
    if (fragDistance <= fogStart) {
        return 0.0;
    } else if (fragDistance >= fogEnd) {
        return 1.0;
    }

    return smoothstep(fogStart, fogEnd, fragDistance);
#else
    return 1.0;
#endif
}

vec4 _exp2Fog(vec4 fragColor, float fragDistance, vec4 fogColor, float fogDensity) {
#ifdef USE_FOG
    float dist = fragDistance * fogDensity;
    // Obsidian Edition: OpenGL's formulas, which 1.6.4 relies on: GL_EXP (under water and in lava) is e^-(d*c), and
    // GL_EXP2 is e^-(d*c)^2 (Celeritas uses 2^-(d*c)^2 for both).
#ifdef USE_FOG_EXP1
    float factor = clamp(exp(-dist), 0.0, 1.0);
#else
    float factor = clamp(exp(-dist * dist), 0.0, 1.0);
#endif
    vec3 blended = mix(fogColor.rgb, fragColor.rgb, factor * fogColor.a);

    return vec4(blended, fragColor.a); // alpha value of fragment cannot be modified
#else
    return fragColor;
#endif
}

float getFragDistance(int fogShape, vec3 position) {
    // Use the maximum of the horizontal and vertical distance to get cylindrical fog if fog shape is cylindrical
    if (fogShape == FOG_SHAPE_CYLINDRICAL) {
        return max(length(position.xz), abs(position.y));
    } else {
        return length(position);
    }
}