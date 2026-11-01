package shiftmatch.matching.grpc;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@javax.annotation.Generated(
    value = "by gRPC proto compiler (version 1.68.1)",
    comments = "Source: matching.proto")
@io.grpc.stub.annotations.GrpcGenerated
public final class MatchingServiceGrpc {

  private MatchingServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "shiftmatch.matching.MatchingService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<shiftmatch.matching.grpc.AnsoegerAnmodning,
      shiftmatch.matching.grpc.VurderingsSvar> getVurderAnsoegereMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "VurderAnsoegere",
      requestType = shiftmatch.matching.grpc.AnsoegerAnmodning.class,
      responseType = shiftmatch.matching.grpc.VurderingsSvar.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<shiftmatch.matching.grpc.AnsoegerAnmodning,
      shiftmatch.matching.grpc.VurderingsSvar> getVurderAnsoegereMethod() {
    io.grpc.MethodDescriptor<shiftmatch.matching.grpc.AnsoegerAnmodning, shiftmatch.matching.grpc.VurderingsSvar> getVurderAnsoegereMethod;
    if ((getVurderAnsoegereMethod = MatchingServiceGrpc.getVurderAnsoegereMethod) == null) {
      synchronized (MatchingServiceGrpc.class) {
        if ((getVurderAnsoegereMethod = MatchingServiceGrpc.getVurderAnsoegereMethod) == null) {
          MatchingServiceGrpc.getVurderAnsoegereMethod = getVurderAnsoegereMethod =
              io.grpc.MethodDescriptor.<shiftmatch.matching.grpc.AnsoegerAnmodning, shiftmatch.matching.grpc.VurderingsSvar>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "VurderAnsoegere"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  shiftmatch.matching.grpc.AnsoegerAnmodning.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  shiftmatch.matching.grpc.VurderingsSvar.getDefaultInstance()))
              .setSchemaDescriptor(new MatchingServiceMethodDescriptorSupplier("VurderAnsoegere"))
              .build();
        }
      }
    }
    return getVurderAnsoegereMethod;
  }

  private static volatile io.grpc.MethodDescriptor<shiftmatch.matching.grpc.VagtAnmodning,
      shiftmatch.matching.grpc.VurderingsSvar> getVurderVagterMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "VurderVagter",
      requestType = shiftmatch.matching.grpc.VagtAnmodning.class,
      responseType = shiftmatch.matching.grpc.VurderingsSvar.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<shiftmatch.matching.grpc.VagtAnmodning,
      shiftmatch.matching.grpc.VurderingsSvar> getVurderVagterMethod() {
    io.grpc.MethodDescriptor<shiftmatch.matching.grpc.VagtAnmodning, shiftmatch.matching.grpc.VurderingsSvar> getVurderVagterMethod;
    if ((getVurderVagterMethod = MatchingServiceGrpc.getVurderVagterMethod) == null) {
      synchronized (MatchingServiceGrpc.class) {
        if ((getVurderVagterMethod = MatchingServiceGrpc.getVurderVagterMethod) == null) {
          MatchingServiceGrpc.getVurderVagterMethod = getVurderVagterMethod =
              io.grpc.MethodDescriptor.<shiftmatch.matching.grpc.VagtAnmodning, shiftmatch.matching.grpc.VurderingsSvar>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "VurderVagter"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  shiftmatch.matching.grpc.VagtAnmodning.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  shiftmatch.matching.grpc.VurderingsSvar.getDefaultInstance()))
              .setSchemaDescriptor(new MatchingServiceMethodDescriptorSupplier("VurderVagter"))
              .build();
        }
      }
    }
    return getVurderVagterMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static MatchingServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MatchingServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MatchingServiceStub>() {
        @java.lang.Override
        public MatchingServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MatchingServiceStub(channel, callOptions);
        }
      };
    return MatchingServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static MatchingServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MatchingServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MatchingServiceBlockingStub>() {
        @java.lang.Override
        public MatchingServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MatchingServiceBlockingStub(channel, callOptions);
        }
      };
    return MatchingServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static MatchingServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MatchingServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MatchingServiceFutureStub>() {
        @java.lang.Override
        public MatchingServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MatchingServiceFutureStub(channel, callOptions);
        }
      };
    return MatchingServiceFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     * <pre>
     * Én vagt og flere vikarer, fx alle ansøgere til en vagt (UC-9).
     * </pre>
     */
    default void vurderAnsoegere(shiftmatch.matching.grpc.AnsoegerAnmodning request,
        io.grpc.stub.StreamObserver<shiftmatch.matching.grpc.VurderingsSvar> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getVurderAnsoegereMethod(), responseObserver);
    }

    /**
     * <pre>
     * Én vikar og flere vagter, fx de ledige vagter (UC-6).
     * </pre>
     */
    default void vurderVagter(shiftmatch.matching.grpc.VagtAnmodning request,
        io.grpc.stub.StreamObserver<shiftmatch.matching.grpc.VurderingsSvar> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getVurderVagterMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service MatchingService.
   */
  public static abstract class MatchingServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return MatchingServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service MatchingService.
   */
  public static final class MatchingServiceStub
      extends io.grpc.stub.AbstractAsyncStub<MatchingServiceStub> {
    private MatchingServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MatchingServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MatchingServiceStub(channel, callOptions);
    }

    /**
     * <pre>
     * Én vagt og flere vikarer, fx alle ansøgere til en vagt (UC-9).
     * </pre>
     */
    public void vurderAnsoegere(shiftmatch.matching.grpc.AnsoegerAnmodning request,
        io.grpc.stub.StreamObserver<shiftmatch.matching.grpc.VurderingsSvar> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getVurderAnsoegereMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     * <pre>
     * Én vikar og flere vagter, fx de ledige vagter (UC-6).
     * </pre>
     */
    public void vurderVagter(shiftmatch.matching.grpc.VagtAnmodning request,
        io.grpc.stub.StreamObserver<shiftmatch.matching.grpc.VurderingsSvar> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getVurderVagterMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service MatchingService.
   */
  public static final class MatchingServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<MatchingServiceBlockingStub> {
    private MatchingServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MatchingServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MatchingServiceBlockingStub(channel, callOptions);
    }

    /**
     * <pre>
     * Én vagt og flere vikarer, fx alle ansøgere til en vagt (UC-9).
     * </pre>
     */
    public shiftmatch.matching.grpc.VurderingsSvar vurderAnsoegere(shiftmatch.matching.grpc.AnsoegerAnmodning request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getVurderAnsoegereMethod(), getCallOptions(), request);
    }

    /**
     * <pre>
     * Én vikar og flere vagter, fx de ledige vagter (UC-6).
     * </pre>
     */
    public shiftmatch.matching.grpc.VurderingsSvar vurderVagter(shiftmatch.matching.grpc.VagtAnmodning request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getVurderVagterMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service MatchingService.
   */
  public static final class MatchingServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<MatchingServiceFutureStub> {
    private MatchingServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MatchingServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MatchingServiceFutureStub(channel, callOptions);
    }

    /**
     * <pre>
     * Én vagt og flere vikarer, fx alle ansøgere til en vagt (UC-9).
     * </pre>
     */
    public com.google.common.util.concurrent.ListenableFuture<shiftmatch.matching.grpc.VurderingsSvar> vurderAnsoegere(
        shiftmatch.matching.grpc.AnsoegerAnmodning request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getVurderAnsoegereMethod(), getCallOptions()), request);
    }

    /**
     * <pre>
     * Én vikar og flere vagter, fx de ledige vagter (UC-6).
     * </pre>
     */
    public com.google.common.util.concurrent.ListenableFuture<shiftmatch.matching.grpc.VurderingsSvar> vurderVagter(
        shiftmatch.matching.grpc.VagtAnmodning request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getVurderVagterMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_VURDER_ANSOEGERE = 0;
  private static final int METHODID_VURDER_VAGTER = 1;

  private static final class MethodHandlers<Req, Resp> implements
      io.grpc.stub.ServerCalls.UnaryMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ServerStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ClientStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.BidiStreamingMethod<Req, Resp> {
    private final AsyncService serviceImpl;
    private final int methodId;

    MethodHandlers(AsyncService serviceImpl, int methodId) {
      this.serviceImpl = serviceImpl;
      this.methodId = methodId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public void invoke(Req request, io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_VURDER_ANSOEGERE:
          serviceImpl.vurderAnsoegere((shiftmatch.matching.grpc.AnsoegerAnmodning) request,
              (io.grpc.stub.StreamObserver<shiftmatch.matching.grpc.VurderingsSvar>) responseObserver);
          break;
        case METHODID_VURDER_VAGTER:
          serviceImpl.vurderVagter((shiftmatch.matching.grpc.VagtAnmodning) request,
              (io.grpc.stub.StreamObserver<shiftmatch.matching.grpc.VurderingsSvar>) responseObserver);
          break;
        default:
          throw new AssertionError();
      }
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public io.grpc.stub.StreamObserver<Req> invoke(
        io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        default:
          throw new AssertionError();
      }
    }
  }

  public static final io.grpc.ServerServiceDefinition bindService(AsyncService service) {
    return io.grpc.ServerServiceDefinition.builder(getServiceDescriptor())
        .addMethod(
          getVurderAnsoegereMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              shiftmatch.matching.grpc.AnsoegerAnmodning,
              shiftmatch.matching.grpc.VurderingsSvar>(
                service, METHODID_VURDER_ANSOEGERE)))
        .addMethod(
          getVurderVagterMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              shiftmatch.matching.grpc.VagtAnmodning,
              shiftmatch.matching.grpc.VurderingsSvar>(
                service, METHODID_VURDER_VAGTER)))
        .build();
  }

  private static abstract class MatchingServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    MatchingServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return shiftmatch.matching.grpc.Matching.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("MatchingService");
    }
  }

  private static final class MatchingServiceFileDescriptorSupplier
      extends MatchingServiceBaseDescriptorSupplier {
    MatchingServiceFileDescriptorSupplier() {}
  }

  private static final class MatchingServiceMethodDescriptorSupplier
      extends MatchingServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    MatchingServiceMethodDescriptorSupplier(java.lang.String methodName) {
      this.methodName = methodName;
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.MethodDescriptor getMethodDescriptor() {
      return getServiceDescriptor().findMethodByName(methodName);
    }
  }

  private static volatile io.grpc.ServiceDescriptor serviceDescriptor;

  public static io.grpc.ServiceDescriptor getServiceDescriptor() {
    io.grpc.ServiceDescriptor result = serviceDescriptor;
    if (result == null) {
      synchronized (MatchingServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new MatchingServiceFileDescriptorSupplier())
              .addMethod(getVurderAnsoegereMethod())
              .addMethod(getVurderVagterMethod())
              .build();
        }
      }
    }
    return result;
  }
}
