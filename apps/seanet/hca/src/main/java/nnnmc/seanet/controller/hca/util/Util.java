/**
 * Copyright (c) 2012, 2013, Huawei Technologies Co., Ltd.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package nnnmc.seanet.controller.hca.util;

import java.io.IOException;
import java.util.Base64;

import nnnmc.seanet.controller.hca.PofChannelHandler;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.apache.http.entity.StringEntity;


import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;


import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.conn.ssl.TrustStrategy;
import org.apache.http.ssl.SSLContextBuilder;

import java.io.InputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.List;
import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Convert String-to-byte and byte-to-String methods.
 */
public final class Util {
	/**
	 * Read the name ascii byte[] from channel and convert to String.
	 * @param data  current channel buffer
	 * @return name string
	 */
	private static final Logger log = LoggerFactory.getLogger(Util.class);
	public static String  get(String url) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;
		String resData = null;
		try {
			httpclient = HttpClients.createDefault();
			HttpGet requset = new HttpGet(url);
			requset.addHeader("Accept","application/json");
			requset.addHeader("Authorization", "Basic " + Base64.getUrlEncoder().encodeToString(("onos" + ":" + "RockAndRoll666!").getBytes()));
			response = httpclient.execute(requset);

			if(response.getStatusLine().getStatusCode() == 200) {
				if(response.getEntity().getContentLength() != 0) {
					resData = EntityUtils.toString(response.getEntity());
				}
			}

		} catch (Exception e) {
			log.error(e.getMessage());

		} finally {
			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
		}
		return resData;
	}


	public static int  post(String url,String jsonString) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;
		String resData = null;
		try {
			httpclient = HttpClients.createDefault();
			HttpPost post = new HttpPost(url);
			post.addHeader("Content-Type","application/json");
			post.addHeader("Accept","application/json");
			post.addHeader("Authorization", "Basic " + Base64.getUrlEncoder().encodeToString(("onos" + ":" + "RockAndRoll666!").getBytes()));
			StringEntity postingString = new StringEntity(jsonString,"utf-8");
			post.setEntity(postingString);
			response = httpclient.execute(post);

		} catch (Exception e) {
			log.error(e.getMessage());

		} finally {
			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
		}
		return response.getStatusLine().getStatusCode();
	}

	public static int  delete(String url) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;

		try {
			httpclient = HttpClients.createDefault();
			HttpDelete delete = new HttpDelete(url);
			delete.addHeader("Accept","application/json");
			delete.addHeader("Authorization", "Basic " + Base64.getUrlEncoder().encodeToString(("onos" + ":" + "RockAndRoll666!").getBytes()));
			response = httpclient.execute(delete);			
			
		} catch (Exception e) {
			log.error(e.getMessage());

		} finally {

			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
		}
		return response.getStatusLine().getStatusCode();
	}

	public static CloseableHttpClient createSSLClientDefault() {
		try {
			SSLContext sslContext = new SSLContextBuilder().loadTrustMaterial(null, new TrustStrategy() {
				// 信任所有
				public boolean isTrusted(X509Certificate[] chain, String authType) throws CertificateException {
					return true;
				}
			}).build();
			HostnameVerifier hostnameVerifier = NoopHostnameVerifier.INSTANCE;
			SSLConnectionSocketFactory sslsf = new SSLConnectionSocketFactory(sslContext, hostnameVerifier);
			return HttpClients.custom().setSSLSocketFactory(sslsf).build();
		} catch (KeyManagementException e) {
			e.printStackTrace();
		} catch (NoSuchAlgorithmException e) {
			e.printStackTrace();
		} catch (KeyStoreException e) {
			e.printStackTrace();
		}
		return HttpClients.createDefault();

	}

	public static String  getHttps(String url) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;
		String resData = null;
		try {
			httpclient = Util.createSSLClientDefault();
			HttpGet requset = new HttpGet(url);
			requset.addHeader("Accept","application/json");
			requset.addHeader("Authorization", "Basic " + Base64.getUrlEncoder().encodeToString(("onos" + ":" + "RockAndRoll666!").getBytes()));
			response = httpclient.execute(requset);

			if(response.getStatusLine().getStatusCode() == 200) {
				if(response.getEntity().getContentLength() != 0) {
					resData = EntityUtils.toString(response.getEntity());
				}
			}

		} catch (Exception e) {
			log.error(e.getMessage());

		} finally {
			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					log.error(e.getMessage());
				}
			}
		}
		return resData;
	}


	public static List<String> executeNewFlow(List<String> commands) {
		List<String> rspList = new ArrayList<String>();
		Runtime run = Runtime.getRuntime();
		try {
			Process proc = run.exec("/bin/bash", null, null);
			BufferedReader in = new BufferedReader(new InputStreamReader(proc.getInputStream()));
			PrintWriter out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(proc.getOutputStream())), true);
			for (String line : commands) {
				out.println(line);
			}

			out.println("exit");// 这个命令必须执行，否则in流不结束。
			String rspLine = "";
			while ((rspLine = in.readLine()) != null) {
				log.info(rspLine);
				rspList.add(rspLine);
			}
			proc.waitFor();
			in.close();
			out.close();
			proc.destroy();
		} catch (IOException e1) {
			e1.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		return rspList;
	}

}




