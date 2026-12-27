#version 330 core

#import <sodium:include/fog.glsl>
#import <sodium:include/chunk_vertex.glsl>
#import <sodium:include/chunk_matrices.glsl>
#import <sodium:include/chunk_material.glsl>

out vec4 v_Color;
out vec2 v_TexCoord;

// Obsidian Edition: only with the fade-in, which this game leaves out. The ages were sent for every region each frame.
#if defined(CHUNK_FADE_IN_DURATION_MS) && CHUNK_FADE_IN_DURATION_MS > 0
out float v_ChunkAgeMs;
#endif

out float v_MaterialMipBias;
#ifdef USE_FRAGMENT_DISCARD
out float v_MaterialAlphaCutoff;
#endif

#if defined(USE_FOG_POSTMODERN)
out float v_SphericalFragDistance;
out float v_CylindricalFragDistance;
#elif defined(USE_FOG)
out float v_FragDistance;
#endif

uniform int u_FogShape;

#ifdef USE_FOG_SMOOTH
uniform float u_CaveFog; // Obsidian Edition: how much fog there is over what gets no light of the sky (Darkness)
out float v_FogShare;
#endif

uniform vec3 u_RegionOffset;

#ifndef CELERITAS_NO_LIGHTMAP
uniform sampler2D u_LightTex; // The light map texture sampler

vec4 _sample_lightmap(sampler2D lightMap, ivec2 uv) {
    // Obsidian Edition: + 8 as 1.6.4 does (EntityRenderer.enableLightmap's texture matrix), so a light level samples the
    // middle of its light-map texel; without it full light blends levels 14 and 15, and terrain looks a little darker.
    return texture(lightMap, clamp((uv + 8.0) / 256.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)));
}
#endif

#ifdef USE_COLOURED_LIGHT
uniform float u_ColourStrength; // Obsidian Edition: 0 white light, 1 the usual colours, 2 the strongest
#endif

#if defined(CHUNK_FADE_IN_DURATION_MS) && CHUNK_FADE_IN_DURATION_MS > 0
uniform float celeritas_ChunkAges[REGION_SIZE];
#endif

void main() {
    _vert_init();

    // Transform the chunk-local vertex position into world model space
    vec3 translation = u_RegionOffset + _get_draw_translation(_draw_id);
    vec3 position = _vert_position + translation;

#if defined(USE_FOG_POSTMODERN)
    v_SphericalFragDistance = getFragDistance(FOG_SHAPE_SPHERICAL, position);
    v_CylindricalFragDistance = getFragDistance(FOG_SHAPE_CYLINDRICAL, position);
#elif defined(USE_FOG)
    v_FragDistance = getFragDistance(u_FogShape, position);
#endif

#ifdef USE_FOG_SMOOTH
#ifdef CELERITAS_NO_LIGHTMAP
    v_FogShare = 1.0;
#else
    v_FogShare = max(u_CaveFog, min(float(_vert_tex_light_coord.y) / 112.0, 1.0));
#endif
#endif

    // Transform the vertex position into model-view-projection space
    gl_Position = u_ProjectionMatrix * u_ModelViewMatrix * vec4(position, 1.0);

    // Add the light color to the vertex color, and pass the texture coordinates to the fragment shader
#ifdef CELERITAS_NO_LIGHTMAP
    v_Color = _vert_color;
#else
    vec4 light = _sample_lightmap(u_LightTex, _vert_tex_light_coord);
#ifdef USE_COLOURED_LIGHT
    // Obsidian Edition: what block light adds to the light of the sky has the colour of what gives it off (ColouredLight)
    vec3 skyLight = _sample_lightmap(u_LightTex, ivec2(0, _vert_tex_light_coord.y)).rgb;
    vec3 lightColour = _vert_light_colour;
    if (u_ColourStrength != 1.0) {
        lightColour = pow(max(lightColour, vec3(0.0001)), vec3(u_ColourStrength));
    }
    light.rgb -= max(light.rgb - skyLight, vec3(0.0)) * (1.0 - lightColour);
#endif
    v_Color = _vert_color * light;
#endif
    v_TexCoord = _vert_tex_diffuse_coord;

    v_MaterialMipBias = _material_mip_bias(_material_params);
#ifdef USE_FRAGMENT_DISCARD
    v_MaterialAlphaCutoff = _material_alpha_cutoff(_material_params);
#endif
#if defined(CHUNK_FADE_IN_DURATION_MS) && CHUNK_FADE_IN_DURATION_MS > 0
    v_ChunkAgeMs = celeritas_ChunkAges[_draw_id];
#endif
}
