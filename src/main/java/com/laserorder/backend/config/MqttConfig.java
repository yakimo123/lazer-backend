package com.laserorder.backend.config;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;

@Configuration
public class MqttConfig {

    @Value("${mqtt.broker.url:tcp://localhost:1883}")
    private String brokerUrl;

    @Value("${mqtt.client.id:lazer_backend}")
    private String baseClientId;

    // Append a random UUID to prevent Client ID collisions if multiple instances run
    private final String clientId = baseClientId + "_" + java.util.UUID.randomUUID().toString().substring(0, 8);

    @Value("${mqtt.username:}")
    private String username;

    @Value("${mqtt.password:}")
    private String password;

    /** Topic that the laser machine PC publishes its status updates to */
    public static final String MACHINE_STATUS_TOPIC = "lazer/machines/status";

    @Bean
    public MqttPahoClientFactory mqttClientFactory() {
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[]{brokerUrl});
        if (!username.isEmpty()) options.setUserName(username);
        if (!password.isEmpty()) options.setPassword(password.toCharArray());
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(30);
        options.setKeepAliveInterval(60);
        factory.setConnectionOptions(options);
        return factory;
    }

    // ─── OUTBOUND: Backend → Machine PC ────────────────────────────────────────

    @Bean
    public MessageChannel mqttOutboundChannel() {
        return new DirectChannel();
    }

    @Bean
    @ServiceActivator(inputChannel = "mqttOutboundChannel")
    public MessageHandler mqttOutbound() {
        MqttPahoMessageHandler handler =
            new MqttPahoMessageHandler(clientId + "_pub", mqttClientFactory());
        handler.setAsync(true);
        handler.setDefaultTopic("lazer/orders");
        return handler;
    }

    // ─── INBOUND: Machine PC → Backend ─────────────────────────────────────────

    /**
     * Receives messages published by the laser machine PC on {@code lazer/machines/status}.
     * Routed to {@link com.laserorder.backend.listener.MachineStatusListener} via @ServiceActivator.
     */
    @Bean
    public MessageChannel mqttInboundChannel() {
        return new DirectChannel();
    }

    /**
     * Subscribes to the machine status topic with a dedicated subscriber client ID
     * to avoid conflict with the publisher client.
     */
    @Bean
    public MqttPahoMessageDrivenChannelAdapter mqttInbound() {
        MqttPahoMessageDrivenChannelAdapter adapter =
            new MqttPahoMessageDrivenChannelAdapter(
                clientId + "_sub",
                mqttClientFactory(),
                MACHINE_STATUS_TOPIC
            );
        adapter.setCompletionTimeout(5000);
        adapter.setConverter(new DefaultPahoMessageConverter());
        adapter.setQos(1);
        adapter.setOutputChannel(mqttInboundChannel());
        return adapter;
    }
}
