# TFTP Throughput Report

I have implemented a form of TFTP with client and server using TCP's Sliding Window scheme on top of UDP.  
Timeouts were calculated with a form of EWMA and the system is able to send both read and write requests.  Images are
encrypted using an XOR key that gets shifted every 64 bytes.  Key exchange occurs in the handshake.
