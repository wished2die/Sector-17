#version 330
uniform sampler2D SceneSampler;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 delta = (texCoord - .5) * 1.65;
    vec3 base = texture(SceneSampler, texCoord).rgb;
    float light = dot(base, vec3(.2126,.7152,.0722));
    vec3 grade = mix(base,vec3(light),.19) * vec3(.86,.99,1.04);
    grade += vec3(.006,.016,.026) * (1.-light);
    fragColor = vec4(grade * (1. - .27 * smoothstep(.16,1.2,dot(delta,delta))),1.);
}
